package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.api.event.EventBus;
import io.github.joaccog.spoticraft.core.catalog.CatalogUpdated;
import io.github.joaccog.spoticraft.core.playback.PlayerQueue;
import io.github.joaccog.spoticraft.core.playback.Session;
import io.github.joaccog.spoticraft.core.playback.SessionStore;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.io.IOException;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Keeps where the listener left off for the next game, when the settings ask for it. The track comes back once the
 * catalog first knows it, waiting paused until the listener carries on.
 */
@Singleton
final class SessionKeeper {
    private static final Logger LOGGER = LoggerFactory.getLogger(SessionKeeper.class);

    private final PlayerQueue queue;
    private final SessionStore store;
    private final Preferences preferences;
    private final EventBus events;
    private final AtomicBoolean restored = new AtomicBoolean();

    @Inject
    SessionKeeper(PlayerQueue queue, SessionStore store, Preferences preferences, EventBus events) {
        this.queue = queue;
        this.store = store;
        this.preferences = preferences;
        this.events = events;
    }

    /** Takes back the last session once the catalog first fills in. Call it once, before the catalog fills in. */
    void start() {
        events.subscribe(CatalogUpdated.class, updated -> {
            if (updated.trackCount() > 0 && restored.compareAndSet(false, true)) {
                restore();
            }
        });
    }

    /** Keeps where the listener is now, or forgets the last session when the settings do not resume. */
    void save() {
        try {
            store.save(preferences.current().playback().resume() ? queue.session() : Optional.empty());
        } catch (IOException e) {
            LOGGER.warn("Could not keep where you left off: {}", e.getMessage());
        }
    }

    private void restore() {
        if (!preferences.current().playback().resume()) {
            return;
        }
        try {
            Optional<Session> left = store.load();
            if (left.isPresent() && !queue.restore(left.get())) {
                LOGGER.info(
                        "The track you left off with is no longer in the library: {}",
                        left.get().trackId());
            }
        } catch (IOException e) {
            LOGGER.warn("Could not take back where you left off: {}", e.getMessage());
        }
    }
}
