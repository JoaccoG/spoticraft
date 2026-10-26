package io.github.joaccog.spoticraft.core.event;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.api.event.Event;
import io.github.joaccog.spoticraft.api.event.Subscription;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class ExecutorEventBusTest {
    private static final Executor DIRECT = Runnable::run;

    private final ExecutorService virtualThreads = Executors.newVirtualThreadPerTaskExecutor();
    private final List<Throwable> failures = Collections.synchronizedList(new ArrayList<>());
    private final ExecutorEventBus bus =
            new ExecutorEventBus(virtualThreads, (event, failure) -> failures.add(failure));

    @AfterEach
    void stopExecutor() {
        virtualThreads.close();
    }

    @Test
    void deliversEventsOfTheSubscribedTypeAndItsSubtypes() {
        List<Event> received = new ArrayList<>();
        bus.subscribe(TestEvent.class, DIRECT, received::add);

        bus.publish(new Ping(1));
        bus.publish(new Pong(2));
        bus.publish(new Unrelated());

        assertThat(received).containsExactly(new Ping(1), new Pong(2));
    }

    @Test
    void deliversOnlyTheSubscribedSubtype() {
        List<Ping> received = new ArrayList<>();
        bus.subscribe(Ping.class, DIRECT, received::add);

        bus.publish(new Ping(1));
        bus.publish(new Pong(2));

        assertThat(received).containsExactly(new Ping(1));
    }

    @Test
    void keepsPublishOrderForEachSubscriber() throws InterruptedException {
        int count = 10_000;
        List<Integer> received = Collections.synchronizedList(new ArrayList<>());
        CountDownLatch done = new CountDownLatch(count);
        bus.subscribe(Ping.class, ping -> {
            received.add(ping.number());
            done.countDown();
        });

        IntStream.range(0, count).forEach(number -> bus.publish(new Ping(number)));

        assertThat(done.await(10, TimeUnit.SECONDS)).isTrue();
        assertThat(received)
                .containsExactlyElementsOf(IntStream.range(0, count).boxed().toList());
    }

    @Test
    void aSlowSubscriberDoesNotDelayTheOthers() throws InterruptedException {
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch fastReceived = new CountDownLatch(1);
        bus.subscribe(Ping.class, ping -> awaitQuietly(release));
        bus.subscribe(Ping.class, ping -> fastReceived.countDown());

        bus.publish(new Ping(1));

        assertThat(fastReceived.await(5, TimeUnit.SECONDS)).isTrue();
        release.countDown();
    }

    @Test
    void reportsAFailingHandlerAndKeepsDelivering() {
        List<Ping> received = new ArrayList<>();
        IllegalStateException broken = new IllegalStateException("broken subscriber");
        bus.subscribe(Ping.class, DIRECT, ping -> {
            if (ping.number() == 1) {
                throw broken;
            }
            received.add(ping);
        });
        List<Ping> other = new ArrayList<>();
        bus.subscribe(Ping.class, DIRECT, other::add);

        bus.publish(new Ping(1));
        bus.publish(new Ping(2));

        assertThat(failures).containsExactly(broken);
        assertThat(received).containsExactly(new Ping(2));
        assertThat(other).containsExactly(new Ping(1), new Ping(2));
    }

    @Test
    void runsHandlersOnTheChosenExecutor() {
        List<Runnable> tasks = new ArrayList<>();
        List<Ping> received = new ArrayList<>();
        bus.subscribe(Ping.class, tasks::add, received::add);

        bus.publish(new Ping(1));
        bus.publish(new Ping(2));

        assertThat(received).isEmpty();
        assertThat(tasks).hasSize(1);
        tasks.getFirst().run();
        assertThat(received).containsExactly(new Ping(1), new Ping(2));
    }

    @Test
    void stopsDeliveringOnceClosedEvenForPendingEvents() {
        List<Runnable> tasks = new ArrayList<>();
        List<Ping> received = new ArrayList<>();
        Subscription subscription = bus.subscribe(Ping.class, tasks::add, received::add);

        bus.publish(new Ping(1));
        subscription.close();
        bus.publish(new Ping(2));
        tasks.forEach(Runnable::run);

        assertThat(received).isEmpty();
    }

    @Test
    void reportsEventsThatTheExecutorRejects() {
        RejectedExecutionException rejected = new RejectedExecutionException("game is stopping");
        bus.subscribe(
                Ping.class,
                task -> {
                    throw rejected;
                },
                ping -> {});

        bus.publish(new Ping(1));

        assertThat(failures).containsExactly(rejected);
    }

    private static void awaitQuietly(CountDownLatch latch) {
        try {
            latch.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private sealed interface TestEvent extends Event permits Ping, Pong {}

    private record Ping(int number) implements TestEvent {}

    private record Pong(int number) implements TestEvent {}

    private record Unrelated() implements Event {}
}
