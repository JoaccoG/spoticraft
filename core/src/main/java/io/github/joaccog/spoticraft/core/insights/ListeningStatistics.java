package io.github.joaccog.spoticraft.core.insights;

import io.github.joaccog.spoticraft.api.event.EventBus;
import io.github.joaccog.spoticraft.core.catalog.Catalog;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.InstantSource;
import org.jspecify.annotations.Nullable;

/**
 * Works out the listening statistics of the period the listener asks for, and works them out again each time a listen
 * is saved, so they stay current while the listener looks at them. The history is read on the bus, never on the
 * thread that asks, and the result is announced with {@link StatsChanged}. A history that cannot be read reaches the
 * bus's failure handler.
 */
@Singleton
public final class ListeningStatistics {
    private final ListeningHistory history;
    private final Catalog catalog;
    private final EventBus events;
    private final InstantSource clock;

    /** The period asked for last, or null before the first request. */
    private volatile @Nullable StatsPeriod asked;

    @Inject
    public ListeningStatistics(ListeningHistory history, Catalog catalog, EventBus events, InstantSource clock) {
        this.history = history;
        this.catalog = catalog;
        this.events = events;
        this.clock = clock;
    }

    /** Starts answering requests and following the history. Call it once. */
    public void start() {
        events.subscribe(StatsRequested.class, requested -> workOut(requested.period()));
        events.subscribe(ListenRecorded.class, recorded -> workOutAgain());
        events.subscribe(HistoryCleared.class, cleared -> workOutAgain());
    }

    /** Asks for the statistics of a period. They arrive with {@link StatsChanged}. */
    public void request(StatsPeriod period) {
        asked = period;
        events.publish(new StatsRequested(period));
    }

    /** Works out again the period asked for last, if any. */
    private void workOutAgain() {
        StatsPeriod period = asked;
        if (period != null) {
            workOut(period);
        }
    }

    private void workOut(StatsPeriod period) {
        try {
            ListeningStats stats =
                    ListeningStats.of(period, history.listeningSince(period.since(clock.instant())), catalog::track);
            events.publish(new StatsChanged(stats));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the listening history", e);
        }
    }
}
