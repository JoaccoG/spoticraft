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
 * Plays one track at a time through the audio pipeline and announces what happens with {@link PlaybackEvent}s. Safe to
 * use from any thread: a later call always wins over a track that is still opening.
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
     * Stops the track that is playing or opening.
     *
     * @return false when nothing was playing
     */
    public synchronized boolean stop() {
        boolean wasPlaying = held != null;
        letGo();
        return wasPlaying;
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
                : Optional.of(
                        new PlaybackProgress(current.track().id(), current.position, current.since, current.length));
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
            if (previous.started) {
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
        if (!target.started) {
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
        Throwable cause = failure;
        while ((cause instanceof CompletionException || cause instanceof UncheckedIOException)
                && cause.getCause() != null) {
            cause = cause.getCause();
        }
        String message = cause == null ? null : cause.getMessage();
        return message == null ? "Unknown problem" : message;
    }

    /** The track the player holds and where it stands in it. Only touched while holding the player's lock. */
    private static final class Held {
        private final Track track;
        /** Whether the track has started, so it was announced. */
        private boolean started;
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
    }
}
