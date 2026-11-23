package io.github.joaccog.spoticraft.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import dagger.Binds;
import dagger.Component;
import dagger.Module;
import dagger.Provides;
import io.github.joaccog.spoticraft.api.event.Event;
import io.github.joaccog.spoticraft.api.event.EventBus;
import io.github.joaccog.spoticraft.core.event.EventDelivery;
import io.github.joaccog.spoticraft.core.event.EventFailureHandler;
import io.github.joaccog.spoticraft.core.event.ExecutorEventBus;
import jakarta.inject.Singleton;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import org.junit.jupiter.api.Test;

class SpoticraftComponentTest {
    private final TestComponent component = DaggerSpoticraftComponentTest_TestComponent.create();

    @Test
    void buildsTheGraphOnAnyPlatform() {
        assertThatCode(() -> component.spoticraft().start()).doesNotThrowAnyException();
    }

    @Test
    void sharesOneSpoticraftAndOneBusAcrossTheGraph() {
        assertThat(component.spoticraft()).isSameAs(component.spoticraft());
        assertThat(component.eventBus()).isSameAs(component.eventBus());
    }

    @Test
    void sharesOneGameMusicThatLeavesTheGameNoMusicToPlay() {
        assertThat(component.gameMusic()).isSameAs(component.gameMusic());
        assertThat(component.gameMusic().select(null)).isNull();
    }

    @Test
    void carriesEventsThroughTheGraph() {
        List<Ping> received = new ArrayList<>();
        component.eventBus().subscribe(Ping.class, received::add);

        component.eventBus().publish(new Ping(1));

        assertThat(received).containsExactly(new Ping(1));
    }

    @Singleton
    @Component(
            modules = {
                TestPlatformModule.class,
                TestEventModule.class,
                CatalogModule.class,
                AudioModule.class,
                StorageModule.class,
                CollectionsModule.class,
                ContextModule.class
            })
    interface TestComponent extends SpoticraftComponent {}

    @Module
    interface TestPlatformModule {
        @Provides
        static Platform platform() {
            return new TestPlatform(Path.of("build/test-run"));
        }

        @Provides
        static PipelineSounds pipelineSounds() {
            return PipelineSound::new;
        }
    }

    /** The real bus on the test thread, so deliveries happen before publish returns. */
    @Module
    interface TestEventModule {
        @Binds
        EventBus eventBus(ExecutorEventBus bus);

        @Provides
        @EventDelivery
        static Executor delivery() {
            return Runnable::run;
        }

        @Provides
        static EventFailureHandler failures() {
            return (event, failure) -> {
                throw new AssertionError("A handler failed on " + event, failure);
            };
        }
    }

    private record Ping(int number) implements Event {}

    private record TestPlatform(Path gameDirectory) implements Platform {
        @Override
        public String name() {
            return "Test";
        }

        @Override
        public Path configDirectory() {
            return gameDirectory.resolve("config");
        }

        @Override
        public boolean development() {
            return true;
        }
    }
}
