package io.github.joaccog.spoticraft.core.insights;

import io.github.joaccog.spoticraft.api.event.EventBus;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.io.IOException;

/** Clears the listening history for the player and tells what came from it to start over. */
@Singleton
public final class HistoryEraser {
    private final ListeningHistory history;
    private final EventBus events;

    @Inject
    public HistoryEraser(ListeningHistory history, EventBus events) {
        this.history = history;
        this.events = events;
    }

    /**
     * Forgets every listen and publishes {@link HistoryCleared}.
     *
     * @throws IOException when the history cannot be cleared, in which case it stays as it was
     */
    public void clear() throws IOException {
        history.clear();
        events.publish(new HistoryCleared());
    }
}
