package io.github.joaccog.spoticraft.core.playback;

import io.github.joaccog.spoticraft.api.event.EventBus;
import io.github.joaccog.spoticraft.core.catalog.Catalog;
import io.github.joaccog.spoticraft.core.catalog.Track;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import org.jspecify.annotations.Nullable;

/**
 * Plays one track at a time through the audio pipeline and announces what happens with {@link PlaybackEvent}s and
 * {@link TransportEvent}s. Safe to use from any thread: a later call always wins over a track that is still opening.
 *
 * <p>Pausing lets go of the track's stream and keeps its position, and resuming opens the track again from there.
 * Seeking opens it again from the new position. The sound engine reads a few seconds ahead, so letting go of the
 * stream changes the sound at once where pausing or moving the engine's sound could not.
 */
@Singleton
public final class Player {
    private final Catalog catalog;
    private final AudioPipeline pipeline;
    private final AudioOutput output;
    private final EventBus events;
    private final InstantSource clock;

    /** Counts every stream the player opens or lets go of, so a stream that opens late knows it was replaced. */
    private long request;

    /** The track the player holds, or null when it holds none. */
    private @Nullable Held held;

    @Inject
    public Player(Catalog catalog, AudioPipeline pipeline, AudioOutput output, EventBus events, InstantSource clock) {
        this.catalog = catalog;
        this.pipeline = pipeline;
        this.output = output;
        this.events = events;
        this.clock = clock;
    }

    /**
     * Starts playing a track in place of the current one. The track opens on an audio thread, so it starts a moment
     * later, or a {@link PlaybackFailed} explains why it could not.
     *
     * @return false when the catalog has no such track
     */
    public synchronized boolean play(String trackId) {
        Optional<Track> track = catalog.track(trackId);
        if (track.isEmpty()) {
            return false;
        }
        letGo();
        Held next = new Held(track.get());
        held = next;
        open(next);
        return true;
    }

    /**
     * Holds a track paused at a position without playing it, such as the track the last session left. It claims no
     * music until the listener resumes it, so the game's own music goes on meanwhile.
     *
     * @return false when the catalog has no such track
     */
    public synchronized boolean cue(String trackId, Duration position) {
        Optional<Track> track = catalog.track(trackId);
        if (track.isEmpty()) {
            return false;
        }
        letGo();
        Held next = new Held(track.get());
        next.position = position;
        next.paused = true;
        next.cued = true;
        held = next;
        events.publish(new PlaybackCued(trackId, position));
        return true;
    }

    /** Whether the player holds a track the listener chose, which keeps the game's own music quiet. */
    public synchronized boolean claimsMusic() {
        Held current = held;
        return current != null && !current.cued;
    }

    /**
     * Stops the track that is playing or opening.
     *
     * @return false when nothing was playing
     */
    public synchronized boolean stop() {
        boolean wasPlaying = held != null;
        letGo();
        return wasPlaying;
    }

    /**
     * Pauses the track the player holds. It keeps its place, and the game's music stays quiet while it waits.
     *
     * @return false when there is no track to pause
     */
    public synchronized boolean pause() {
        Held current = held;
        if (current == null || current.paused) {
            return false;
        }
        current.position = current.positionAt(clock.instant());
        current.since = null;
        current.paused = true;
        silence(current);
        if (current.started) {
            events.publish(new PlaybackPaused(current.track().id(), current.position));
        }
        return true;
    }

    /**
     * Plays the paused track again from where it stopped. It opens again first, so it resumes a moment later.
     *
     * @return false when no track is paused
     */
    public synchronized boolean resume() {
        Held current = held;
        if (current == null || !current.paused) {
            return false;
        }
        current.paused = false;
        current.cued = false;
        current.seeking = false;
        open(current);
        return true;
    }

    /**
     * Moves the track the player holds to a position, no further than its end when its length is known. A paused
     * track stays paused there, and a playing one opens again from there, so it carries on a moment later.
     *
     * @return false when there is no track to move
     */
    public synchronized boolean seek(Duration to) {
        Held current = held;
        if (current == null) {
            return false;
        }
        Duration length = current.length;
        Duration target = to.isNegative() ? Duration.ZERO : to;
        current.position = length == null || target.compareTo(length) < 0 ? target : length;
        current.since = null;
        if (current.paused) {
            if (current.started) {
                events.publish(new PlaybackSeeked(current.track().id(), current.position));
            }
            return true;
        }
        silence(current);
        current.seeking = true;
        open(current);
        return true;
    }

    /** The track the player holds, if any. */
    public synchronized Optional<Track> playing() {
        return Optional.ofNullable(held).map(Held::track);
    }

    /** Where the player stands in the track it holds, if it holds one. */
    public synchronized Optional<PlaybackProgress> progress() {
        Held current = held;
        return current == null
                ? Optional.empty()
                : Optional.of(new PlaybackProgress(
                        current.track().id(), current.position, current.since, current.length, current.paused));
    }

    private void open(Held target) {
        long ticket = ++request;
        var _ = pipeline.open(target.track().id(), target.position)
                .whenComplete((stream, failure) -> opened(ticket, target, stream, failure));
    }

    /** Lets go of the track the player holds. A track that had started announces that it was stopped. */
    private void letGo() {
        Held previous = held;
        held = null;
        if (previous != null) {
            silence(previous);
            if (previous.started || previous.cued) {
                events.publish(new PlaybackEnded(previous.track().id(), PlaybackEnded.Reason.STOPPED));
            }
        }
    }

    /** Stops the track's sound. The count goes up first, so the stopped stream's end is ignored. */
    private void silence(Held target) {
        request++;
        PlaybackStream stream = target.stream;
        target.stream = null;
        if (stream != null) {
            output.stop();
            stream.close();
        }
    }

    private synchronized void opened(
            long ticket, Held target, @Nullable PlaybackStream stream, @Nullable Throwable failure) {
        if (ticket != request) {
            if (stream != null) {
                stream.close();
            }
            return;
        }
        if (stream == null) {
            fail(target, failure);
            return;
        }
        CompletableFuture<Void> heard;
        try {
            heard = output.start(target.track(), stream);
        } catch (RuntimeException e) {
            stream.close();
            fail(target, e);
            return;
        }
        target.stream = stream;
        target.position = stream.start();
        target.length = stream.length().orElse(null);
        target.since = clock.instant();
        if (target.started) {
            String id = target.track().id();
            events.publish(
                    target.seeking
                            ? new PlaybackSeeked(id, target.position)
                            : new PlaybackResumed(id, target.position));
        } else {
            target.started = true;
            events.publish(
                    new PlaybackStarted(target.track().id(), target.track().title()));
        }
        var _ = heard.whenComplete((ignored, problem) -> ended(ticket, target, stream, problem));
    }

    private synchronized void ended(long ticket, Held target, PlaybackStream stream, @Nullable Throwable problem) {
        if (ticket != request) {
            return;
        }
        if (unwrap(problem) instanceof OutputInterruptedException) {
            // The game dropped the sound, as when it changes worlds: the track carries on from what was heard.
            target.position = target.positionAt(clock.instant());
            target.since = null;
            target.stream = null;
            target.seeking = false;
            open(target);
            return;
        }
        held = null;
        Throwable failure = problem == null ? failure(stream) : problem;
        events.publish(
                failure == null
                        ? new PlaybackEnded(target.track().id(), PlaybackEnded.Reason.FINISHED)
                        : new PlaybackFailed(target.track().id(), describe(failure)));
    }

    private void fail(Held target, @Nullable Throwable failure) {
        held = null;
        events.publish(new PlaybackFailed(target.track().id(), describe(failure)));
    }

    /** Why the stream could not be read to its end, if it could not. */
    private static @Nullable Throwable failure(PlaybackStream stream) {
        CompletableFuture<Void> ended = stream.whenEnded();
        return ended.isCompletedExceptionally() ? ended.exceptionNow() : null;
    }

    private static String describe(@Nullable Throwable failure) {
        Throwable cause = unwrap(failure);
        String message = cause == null ? null : cause.getMessage();
        return message == null ? "Unknown problem" : message;
    }

    /** The problem a future or a stream wraps, if any. */
    private static @Nullable Throwable unwrap(@Nullable Throwable failure) {
        Throwable cause = failure;
        while ((cause instanceof CompletionException || cause instanceof UncheckedIOException)
                && cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause;
    }

    /** The track the player holds and where it stands in it. Only touched while holding the player's lock. */
    private static final class Held {
        private final Track track;
        /** Whether the track has started, so it was announced. */
        private boolean started;
        /** Whether the listener paused it. */
        private boolean paused;
        /** Whether it waits where the last session left it, never played since. */
        private boolean cued;
        /** Whether it opens again because the listener moved it. */
        private boolean seeking;
        /** Where the track stood when it started playing, or where it stands while it does not play. */
        private Duration position = Duration.ZERO;
        /** When the track started playing from {@link #position}, or null while it does not play. */
        private @Nullable Instant since;

        private @Nullable Duration length;
        /** The stream that plays the track, or null while it opens. */
        private @Nullable PlaybackStream stream;

        Held(Track track) {
            this.track = track;
        }

        Track track() {
            return track;
        }

        Duration positionAt(Instant now) {
            Instant start = since;
            Duration moved = start == null ? position : position.plus(Duration.between(start, now));
            return length == null || moved.compareTo(length) < 0 ? moved : length;
        }
    }
}
