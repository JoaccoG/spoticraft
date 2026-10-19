package io.github.joaccog.spoticraft.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Loader-independent entry point. Each loader calls {@link #init()} once, on the client. */
public final class Spoticraft {
    public static final String MOD_ID = "spoticraft";

    private static final Logger LOGGER = LoggerFactory.getLogger(Spoticraft.class);

    private Spoticraft() {}

    public static void init() {
        LOGGER.info("Initializing Spoticraft");
    }
}
