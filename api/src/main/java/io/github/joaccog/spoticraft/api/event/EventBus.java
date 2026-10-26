package io.github.joaccog.spoticraft.api.event;

import java.util.concurrent.Executor;
import java.util.function.Consumer;

/**
 * Carries events from publishers to subscribers. A subscriber receives every event of its type or of a subtype,
 * one at a time and in the order they were published. Ordering across subscribers is not guaranteed.
 */
public interface EventBus {
    /** Hands the event to every matching subscriber and returns without waiting for them. */
    void publish(Event event);

    /** Subscribes on the bus's shared executor, which never runs on a game thread. */
    <E extends Event> Subscription subscribe(Class<E> type, Consumer<? super E> handler);

    /**
     * Subscribes on the given executor, for example the game's main thread. The handler still receives events one
     * at a time and in publish order.
     */
    <E extends Event> Subscription subscribe(Class<E> type, Executor executor, Consumer<? super E> handler);
}
