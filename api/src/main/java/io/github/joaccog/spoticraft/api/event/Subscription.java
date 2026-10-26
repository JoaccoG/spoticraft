package io.github.joaccog.spoticraft.api.event;

/** A subscriber's registration on the {@link EventBus}. */
public interface Subscription extends AutoCloseable {
    /** Stops delivery, including events that were published but not handled yet. */
    @Override
    void close();
}
