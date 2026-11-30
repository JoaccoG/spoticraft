package io.github.joaccog.spoticraft.core.insights;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.core.catalog.Catalog;
import io.github.joaccog.spoticraft.core.event.ExecutorEventBus;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ListeningStatisticsTest {
    private static final Instant NOW = Instant.parse("2026-11-15T22:00:00Z");
    private static final String SWEDEN = "minecraft:music/game/sweden";

    private final List<Throwable> failures = new ArrayList<>();
    private final ExecutorEventBus events =
            new ExecutorEventBus(Runnable::run, (event, failure) -> failures.add(failure));
    private final List<Instant> askedSince = new ArrayList<>();
    private final List<TrackListening> listening = new ArrayList<>();
    private final ListeningStatistics statistics =
            new ListeningStatistics(new History(), new Catalog(Set.of(), events), events, InstantSource.fixed(NOW));
    private final List<ListeningStats> told = new ArrayList<>();

    ListeningStatisticsTest() {
        events.subscribe(StatsChanged.class, Runnable::run, changed -> told.add(changed.stats()));
        statistics.start();
    }

    @Test
    void worksOutThePeriodAskedFor() {
        listening.add(new TrackListening(SWEDEN, Duration.ofMinutes(4), 2));

        statistics.request(StatsPeriod.MONTH);

        assertThat(askedSince).containsExactly(StatsPeriod.MONTH.since(NOW));
        assertThat(told.getLast().period()).isEqualTo(StatsPeriod.MONTH);
        assertThat(told.getLast().listened()).isEqualTo(Duration.ofMinutes(4));
    }

    @Test
    void worksTheLastPeriodOutAgainWhenAListenIsSaved() {
        statistics.request(StatsPeriod.WEEK);
        listening.add(new TrackListening(SWEDEN, Duration.ofMinutes(4), 1));

        events.publish(new ListenRecorded(new Listen(SWEDEN, NOW, Duration.ofMinutes(4), Listen.Outcome.FINISHED)));

        assertThat(told).hasSize(2);
        assertThat(told.getLast().listens()).isEqualTo(1);
    }

    @Test
    void waitsForTheFirstRequest() {
        events.publish(new ListenRecorded(new Listen(SWEDEN, NOW, Duration.ofMinutes(4), Listen.Outcome.FINISHED)));

        assertThat(told).isEmpty();
        assertThat(failures).isEmpty();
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
        public List<RecentTrack> recentTracks(int limit) {
            return List.of();
        }

        @Override
        public List<TrackListening> listeningSince(Instant since) {
            askedSince.add(since);
            return List.copyOf(listening);
        }
    }
}
