package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.api.event.EventBus;
import io.github.joaccog.spoticraft.core.catalog.CatalogUpdated;
import io.github.joaccog.spoticraft.core.playback.PlaybackEnded;
import io.github.joaccog.spoticraft.core.playback.PlaybackEvent;
import io.github.joaccog.spoticraft.core.playback.PlaybackFailed;
import io.github.joaccog.spoticraft.core.playback.PlaybackStarted;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Loader-independent entry point. Each loader builds its component and calls {@link #start()} once. */
@Singleton
public final class Spoticraft {
    public static final String MOD_ID = "spoticraft";

    private static final Logger LOGGER = LoggerFactory.getLogger(Spoticraft.class);

    private final Platform platform;
    private final EventBus events;

    @Inject
    Spoticraft(Platform platform, EventBus events) {
        this.platform = platform;
        this.events = events;
    }

    public void start() {
        LOGGER.info("Initializing Spoticraft on {}", platform.name());
        events.subscribe(
                CatalogUpdated.class,
                updated -> LOGGER.info(
                        "The catalog has {} tracks: {} with curated metadata, {} that the game plays somewhere",
                        updated.trackCount(),
                        updated.curatedCount(),
                        updated.placedCount()));
        events.subscribe(PlaybackEvent.class, Spoticraft::log);
    }

    private static void log(PlaybackEvent event) {
        switch (event) {
            case PlaybackStarted started -> LOGGER.info("Playing {} ({})", started.title(), started.trackId());
            case PlaybackEnded ended ->
                LOGGER.info(
                        "Stopped playing {}: {}",
                        ended.trackId(),
                        ended.reason().name().toLowerCase(Locale.ROOT));
            case PlaybackFailed failed -> LOGGER.warn("Could not play {}: {}", failed.trackId(), failed.problem());
        }
    }
}
