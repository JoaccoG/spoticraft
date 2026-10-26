package io.github.joaccog.spoticraft.core.event;

import io.github.joaccog.spoticraft.api.event.Event;

/** Receives the failures of event handlers, so one broken subscriber never stops the others. */
public interface EventFailureHandler {
    void handle(Event event, Throwable failure);
}
