package io.github.joaccog.spoticraft.core.event;

import io.github.joaccog.spoticraft.api.event.Event;
import io.github.joaccog.spoticraft.api.event.EventBus;
import io.github.joaccog.spoticraft.api.event.Subscription;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Delivers each subscriber's events through its own serial lane: a queue drained by one task at a time on the
 * subscriber's executor. A slow subscriber only delays itself, and each one sees events in publish order.
 */
@Singleton
public final class ExecutorEventBus implements EventBus {
    private final Executor sharedExecutor;
    private final EventFailureHandler failureHandler;
    private final List<Lane<?>> lanes = new CopyOnWriteArrayList<>();

    @Inject
    public ExecutorEventBus(@EventDelivery Executor sharedExecutor, EventFailureHandler failureHandler) {
        this.sharedExecutor = sharedExecutor;
        this.failureHandler = failureHandler;
    }

    @Override
    public void publish(Event event) {
        for (Lane<?> lane : lanes) {
            lane.offer(event);
        }
    }

    @Override
    public <E extends Event> Subscription subscribe(Class<E> type, Consumer<? super E> handler) {
        return subscribe(type, sharedExecutor, handler);
    }

    @Override
    public <E extends Event> Subscription subscribe(Class<E> type, Executor executor, Consumer<? super E> handler) {
        Lane<E> lane = new Lane<>(type, executor, handler);
        lanes.add(lane);
        return lane;
    }

    private final class Lane<E extends Event> implements Subscription {
        private final Class<E> type;
        private final Executor executor;
        private final Consumer<? super E> handler;
        private final Queue<E> pending = new ConcurrentLinkedQueue<>();
        private final AtomicBoolean draining = new AtomicBoolean();
        private volatile boolean open = true;

        Lane(Class<E> type, Executor executor, Consumer<? super E> handler) {
            this.type = type;
            this.executor = executor;
            this.handler = handler;
        }

        void offer(Event event) {
            if (open && type.isInstance(event)) {
                pending.add(type.cast(event));
                scheduleDrain();
            }
        }

        private void scheduleDrain() {
            if (!draining.compareAndSet(false, true)) {
                return;
            }
            try {
                executor.execute(this::drain);
            } catch (RejectedExecutionException e) {
                draining.set(false);
                E dropped;
                while ((dropped = pending.poll()) != null) {
                    failureHandler.handle(dropped, e);
                }
            }
        }

        private void drain() {
            try {
                E event;
                while (open && (event = pending.poll()) != null) {
                    try {
                        handler.accept(event);
                    } catch (RuntimeException e) {
                        failureHandler.handle(event, e);
                    }
                }
            } finally {
                draining.set(false);
            }
            // An event published after the last poll and before the flag was cleared needs a new drain.
            if (open && !pending.isEmpty()) {
                scheduleDrain();
            }
        }

        @Override
        public void close() {
            open = false;
            lanes.remove(this);
            pending.clear();
        }
    }
}
