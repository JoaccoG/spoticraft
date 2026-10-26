package io.github.joaccog.spoticraft.common;

import dagger.Binds;
import dagger.Module;
import dagger.Provides;
import io.github.joaccog.spoticraft.api.event.EventBus;
import io.github.joaccog.spoticraft.core.event.EventDelivery;
import io.github.joaccog.spoticraft.core.event.EventFailureHandler;
import io.github.joaccog.spoticraft.core.event.ExecutorEventBus;
import jakarta.inject.Singleton;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/** The event bus (ADR-0004). Every platform's component includes this module. */
@Module
public interface EventModule {
    @Binds
    EventBus eventBus(ExecutorEventBus bus);

    @Binds
    EventFailureHandler eventFailureHandler(LoggingEventFailureHandler handler);

    /** Subscribers without their own executor run on virtual threads, so none of them blocks a game thread. */
    @Provides
    @Singleton
    @EventDelivery
    static Executor eventDelivery() {
        return Executors.newThreadPerTaskExecutor(
                Thread.ofVirtual().name("spoticraft-events-", 0).factory());
    }
}
