package io.github.joaccog.spoticraft.common;

import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Spoticraft's audio threads (ADR-0006). They are platform threads, since decoding keeps them busy, and there are as
 * many as tracks open at once. They are daemons, so they never keep the game from closing.
 */
@Singleton
final class AudioWorkers implements Executor {
    private final ExecutorService threads = Executors.newCachedThreadPool(
            Thread.ofPlatform().name("spoticraft-audio-", 0).daemon().factory());

    @Inject
    AudioWorkers() {}

    @Override
    public void execute(Runnable task) {
        threads.execute(task);
    }
}
