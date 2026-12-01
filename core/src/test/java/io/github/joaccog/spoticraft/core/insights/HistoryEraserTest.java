package io.github.joaccog.spoticraft.core.insights;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.joaccog.spoticraft.core.event.ExecutorEventBus;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class HistoryEraserTest {
    private final ExecutorEventBus events = new ExecutorEventBus(Runnable::run, (event, failure) -> {
        throw new AssertionError("A handler failed on " + event, failure);
    });
    private final List<HistoryCleared> told = new ArrayList<>();
    private boolean cleared;
    private boolean broken;

    @Test
    void clearsTheHistoryAndTellsSo() throws IOException {
        events.subscribe(HistoryCleared.class, Runnable::run, told::add);

        new HistoryEraser(new History(), events).clear();

        assertThat(cleared).isTrue();
        assertThat(told).containsExactly(new HistoryCleared());
    }

    @Test
    void tellsNothingWhenTheHistoryCannotBeCleared() {
        events.subscribe(HistoryCleared.class, Runnable::run, told::add);
        broken = true;

        assertThatThrownBy(() -> new HistoryEraser(new History(), events).clear())
                .isInstanceOf(IOException.class);
        assertThat(told).isEmpty();
    }

    private final class History implements ListeningHistory {
        @Override
        public void record(Listen listen) {}

        @Override
        public List<Listen> recent(int limit) {
            return List.of();
        }

        @Override
        public List<RecentTrack> recentTracks(int limit) {
            return List.of();
        }

        @Override
        public List<TrackListening> listeningSince(Instant since) {
            return List.of();
        }

        @Override
        public void clear() throws IOException {
            if (broken) {
                throw new IOException("The disk is full");
            }
            cleared = true;
        }
    }
}
