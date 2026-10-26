package io.github.joaccog.spoticraft.common;

import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Loader-independent entry point. Each loader builds its component and calls {@link #start()} once. */
@Singleton
public final class Spoticraft {
    public static final String MOD_ID = "spoticraft";

    private static final Logger LOGGER = LoggerFactory.getLogger(Spoticraft.class);

    private final Platform platform;

    @Inject
    Spoticraft(Platform platform) {
        this.platform = platform;
    }

    public void start() {
        LOGGER.info("Initializing Spoticraft on {}", platform.name());
    }
}
