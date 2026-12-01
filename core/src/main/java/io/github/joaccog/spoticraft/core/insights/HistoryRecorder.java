package io.github.joaccog.spoticraft.core.insights;

import io.github.joaccog.spoticraft.api.event.EventBus;
import io.github.joaccog.spoticraft.core.playback.PlaybackCued;
import io.github.joaccog.spoticraft.core.playback.PlaybackEnded;
import io.github.joaccog.spoticraft.core.playback.PlaybackEvent;
import io.github.joaccog.spoticraft.core.playback.PlaybackFailed;
import io.github.joaccog.spoticraft.core.playback.PlaybackPaused;
import io.github.joaccog.spoticraft.core.playback.PlaybackResumed;
import io.github.joaccog.spoticraft.core.playback.PlaybackSeeked;
import io.github.joaccog.spoticraft.core.playback.PlaybackStarted;
import io.github.joaccog.spoticraft.core.playback.TransportEvent;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import org.jspecify.annotations.Nullable;

/**
 * Turns what the player plays into the listening history. It follows the player's events on the bus, so recording
 * never slows playback down. The time a track spends paused is not listened time. Each saved listen is announced with
 * {@link ListenRecorded}. A listen that cannot be saved reaches the bus's failure handler.
 */
@Singleton
public final class HistoryRecorder {
    private final EventBus events;
    private final ListeningHistory history;
    private final InstantSource clock;

    private @Nullable Started playing;

    @Inject
    public HistoryRecorder(EventBus events, ListeningHistory history, InstantSource clock) {
        this.events = events;
        this.history = history;
        this.clock = clock;
    }

    /** Starts following the player. Call it once. */
    public void start() {
        events.subscribe(PlaybackEvent.class, this::on);
        events.subscribe(TransportEvent.class, this::onTransport);
    }

    /**
     * Saves the listen of the track still playing, as stopped, so a game that closes mid-track keeps it. Call it once
     * the player is done, before the history closes.
     *
     * @throws IOException when the listen cannot be saved
     */
    public synchronized void stop() throws IOException {
        Started started = playing;
        if (started != null) {
            playing = null;
            history.record(listenOf(started, Listen.Outcome.STOPPED));
        }
    }

    private synchronized void on(PlaybackEvent event) {
        switch (event) {
            case PlaybackStarted started ->
                playing = new Started(started.trackId(), clock.instant(), Duration.ZERO, null);
            case PlaybackEnded ended ->
                finish(
                        ended.trackId(),
                        ended.reason() == PlaybackEnded.Reason.FINISHED
                                ? Listen.Outcome.FINISHED
                                : Listen.Outcome.STOPPED);
            case PlaybackFailed failed -> finish(failed.trackId(), Listen.Outcome.FAILED);
            case PlaybackCued cued -> {}
        }
    }

    private synchronized void onTransport(TransportEvent event) {
        Started started = playing;
        if (started == null || !started.trackId().equals(event.trackId())) {
            return;
        }
        Instant now = clock.instant();
        playing = switch (event) {
            case PlaybackPaused paused -> started.pause(now);
            case PlaybackResumed resumed -> started.resume(now);
            case PlaybackSeeked seeked -> started;
        };
    }

    /** Records the listen of the playing track. A track that failed before it started was never listened to. */
    private void finish(String trackId, Listen.Outcome outcome) {
        Started started = playing;
        if (started == null || !started.trackId().equals(trackId)) {
            return;
        }
        playing = null;
        Listen listen = listenOf(started, outcome);
        try {
            history.record(listen);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save the listen of " + trackId, e);
        }
        events.publish(new ListenRecorded(listen));
    }

    private Listen listenOf(Started started, Listen.Outcome outcome) {
        return new Listen(started.trackId(), started.at(), started.playedFor(clock.instant()), outcome);
    }

    /**
     * A track that started and has not ended yet.
     *
     * @param paused how long it has spent paused before its current pause
     * @param pausedAt when its current pause began, or null while it plays
     */
    private record Started(
            String trackId,
            Instant at,
            Duration paused,
            @Nullable Instant pausedAt) {
        Started pause(Instant now) {
            return pausedAt == null ? new Started(trackId, at, paused, now) : this;
        }

        Started resume(Instant now) {
            Instant since = pausedAt;
            return since == null ? this : new Started(trackId, at, paused.plus(Duration.between(since, now)), null);
        }

        Duration playedFor(Instant now) {
            return Duration.between(at, now).minus(resume(now).paused());
        }
    }
}
