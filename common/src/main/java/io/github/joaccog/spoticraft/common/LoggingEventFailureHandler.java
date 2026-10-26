package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.api.event.Event;
import io.github.joaccog.spoticraft.core.event.EventFailureHandler;
import jakarta.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Logs the failures of event handlers to the game log. */
final class LoggingEventFailureHandler implements EventFailureHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(LoggingEventFailureHandler.class);

    @Inject
    LoggingEventFailureHandler() {}

    @Override
    public void handle(Event event, Throwable failure) {
        LOGGER.error("An event handler failed on {}", event, failure);
    }
}
