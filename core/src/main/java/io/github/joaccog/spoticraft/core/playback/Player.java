package io.github.joaccog.spoticraft.core.playback;

import io.github.joaccog.spoticraft.api.event.EventBus;
import io.github.joaccog.spoticraft.core.catalog.Catalog;
import io.github.joaccog.spoticraft.core.catalog.Track;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.io.UncheckedIOException;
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

    /** Counts every play and stop, so a track that finishes opening late knows it was replaced. */
    private long request;

    private @Nullable Playing playing;

    @Inject
    public Player(Catalog catalog, AudioPipeline pipeline, AudioOutput output, EventBus events) {
        this.catalog = catalog;
        this.pipeline = pipeline;
        this.output = output;
        this.events = events;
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
        long current = replace();
        // The handlers deal with every outcome themselves, so the future they return carries nothing.
        var _ = pipeline.open(trackId).whenComplete((stream, failure) -> opened(current, track.get(), stream, failure));
        return true;
    }

    /**
     * Stops the track that is playing or opening.
     *
     * @return false when nothing was playing
     */
    public synchronized boolean stop() {
        boolean wasPlaying = playing != null;
        replace();
        return wasPlaying;
    }

    /** The track that is playing, if any. */
    public synchronized Optional<Track> playing() {
        return Optional.ofNullable(playing).map(Playing::track);
    }

    /** Starts a new request and stops the current track. The count goes up first, so the stopped track's end is ignored. */
    private long replace() {
        long current = ++request;
        Playing previous = playing;
        playing = null;
        if (previous != null) {
            output.stop();
            previous.stream().close();
            events.publish(new PlaybackEnded(previous.track().id(), PlaybackEnded.Reason.STOPPED));
        }
        return current;
    }

    private synchronized void opened(
            long current, Track track, @Nullable PlaybackStream stream, @Nullable Throwable failure) {
        if (stream == null) {
            if (current == request) {
                events.publish(new PlaybackFailed(track.id(), describe(failure)));
            }
            return;
        }
        if (current != request) {
            stream.close();
            return;
        }
        CompletableFuture<Void> heard;
        try {
            heard = output.start(track, stream);
        } catch (RuntimeException e) {
            stream.close();
            events.publish(new PlaybackFailed(track.id(), describe(e)));
            return;
        }
        playing = new Playing(track, stream);
        events.publish(new PlaybackStarted(track.id(), track.title()));
        var _ = heard.whenComplete((ignored, problem) -> ended(current, track, stream, problem));
    }

    private synchronized void ended(long current, Track track, PlaybackStream stream, @Nullable Throwable problem) {
        if (current != request) {
            return;
        }
        playing = null;
        Throwable failure = problem == null ? failure(stream) : problem;
        events.publish(
                failure == null
                        ? new PlaybackEnded(track.id(), PlaybackEnded.Reason.FINISHED)
                        : new PlaybackFailed(track.id(), describe(failure)));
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

    private record Playing(Track track, PlaybackStream stream) {}
}
