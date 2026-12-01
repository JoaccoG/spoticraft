package io.github.joaccog.spoticraft.core.insights;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.joaccog.spoticraft.core.event.ExecutorEventBus;
import io.github.joaccog.spoticraft.core.playback.PlaybackStarted;
import java.io.IOException;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class RecentlyPlayedTest {
    private static final String SWEDEN = "minecraft:music/game/sweden";
    private static final String CAT = "minecraft:records/cat";
    private static final Instant NOW = Instant.parse("2026-11-13T23:00:00Z");

    private final List<Throwable> failures = new ArrayList<>();
    private final ExecutorEventBus events =
            new ExecutorEventBus(Runnable::run, (event, failure) -> failures.add(failure));
    private final List<RecentTrack> saved = new ArrayList<>();
    private boolean broken;
    private final List<RecentlyPlayedChanged> told = new ArrayList<>();
    private final RecentlyPlayed recent = new RecentlyPlayed(new History(), events, InstantSource.fixed(NOW));

    @Test
    void takesBackTheTracksTheHistoryHas() throws IOException {
        saved.add(new RecentTrack(CAT, NOW.minusSeconds(60)));

        start();

        assertThat(recent.tracks()).containsExactly(new RecentTrack(CAT, NOW.minusSeconds(60)));
        assertThat(told.getLast().tracks()).containsExactly(new RecentTrack(CAT, NOW.minusSeconds(60)));
    }

    @Test
    void startsOverWhenTheHistoryIsCleared() throws IOException {
        saved.add(new RecentTrack(CAT, NOW.minusSeconds(60)));
        start();

        events.publish(new HistoryCleared());

        assertThat(recent.tracks()).isEmpty();
        assertThat(told.getLast().tracks()).isEmpty();
    }

    @Test
    void putsATrackFirstAsSoonAsItStarts() throws IOException {
        saved.add(new RecentTrack(CAT, NOW.minusSeconds(60)));
        saved.add(new RecentTrack(SWEDEN, NOW.minusSeconds(600)));
        start();

        events.publish(new PlaybackStarted(SWEDEN, "Sweden"));

        assertThat(recent.tracks())
                .containsExactly(new RecentTrack(SWEDEN, NOW), new RecentTrack(CAT, NOW.minusSeconds(60)));
        assertThat(told.getLast().tracks()).first().isEqualTo(new RecentTrack(SWEDEN, NOW));
    }

    @Test
    void keepsTheLatestFifty() throws IOException {
        start();

        IntStream.range(0, RecentlyPlayed.LIMIT + 5)
                .forEach(number -> events.publish(new PlaybackStarted("test:track_" + number, "Track")));

        assertThat(recent.tracks()).hasSize(RecentlyPlayed.LIMIT);
        assertThat(recent.tracks().getFirst().trackId()).isEqualTo("test:track_" + (RecentlyPlayed.LIMIT + 4));
        assertThat(failures).isEmpty();
    }

    @Test
    void followsThePlayerEvenWhenTheHistoryCannotBeRead() {
        broken = true;

        assertThatThrownBy(this::start).isInstanceOf(IOException.class);
        events.publish(new PlaybackStarted(CAT, "Cat"));

        assertThat(recent.tracks()).containsExactly(new RecentTrack(CAT, NOW));
    }

    private void start() throws IOException {
        events.subscribe(RecentlyPlayedChanged.class, Runnable::run, told::add);
        recent.start();
    }

    private final class History implements ListeningHistory {
        @Override
        public void clear() {}

        @Override
        public void record(Listen listen) {}

        @Override
        public List<Listen> recent(int limit) {
            return List.of();
        }

        @Override
        public List<RecentTrack> recentTracks(int limit) throws IOException {
            if (broken) {
                throw new IOException("Locked");
            }
            return saved.stream().limit(limit).toList();
        }

        @Override
        public List<TrackListening> listeningSince(Instant since) {
            return List.of();
        }
    }
}
