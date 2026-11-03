package io.github.joaccog.spoticraft.core.insights;

import io.github.joaccog.spoticraft.api.event.EventBus;
import io.github.joaccog.spoticraft.core.playback.PlaybackEnded;
import io.github.joaccog.spoticraft.core.playback.PlaybackEvent;
import io.github.joaccog.spoticraft.core.playback.PlaybackFailed;
import io.github.joaccog.spoticraft.core.playback.PlaybackStarted;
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
 * never slows playback down. A listen that cannot be saved reaches the bus's failure handler.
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
    }

    private synchronized void on(PlaybackEvent event) {
        switch (event) {
            case PlaybackStarted started -> playing = new Started(started.trackId(), clock.instant());
            case PlaybackEnded ended ->
                finish(
                        ended.trackId(),
                        ended.reason() == PlaybackEnded.Reason.FINISHED
                                ? Listen.Outcome.FINISHED
                                : Listen.Outcome.STOPPED);
            case PlaybackFailed failed -> finish(failed.trackId(), Listen.Outcome.FAILED);
        }
    }

    /** Records the listen of the playing track. A track that failed before it started was never listened to. */
    private void finish(String trackId, Listen.Outcome outcome) {
        Started started = playing;
        if (started == null || !started.trackId().equals(trackId)) {
            return;
        }
        playing = null;
        Duration playedFor = Duration.between(started.at(), clock.instant());
        try {
            history.record(new Listen(trackId, started.at(), playedFor, outcome));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not save the listen of " + trackId, e);
        }
    }

    private record Started(String trackId, Instant at) {}
}
