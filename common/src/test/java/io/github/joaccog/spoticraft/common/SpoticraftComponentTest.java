package io.github.joaccog.spoticraft.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import dagger.Component;
import dagger.Module;
import dagger.Provides;
import jakarta.inject.Singleton;
import org.junit.jupiter.api.Test;

class SpoticraftComponentTest {
    @Test
    void buildsTheGraphOnAnyPlatform() {
        TestComponent component = DaggerSpoticraftComponentTest_TestComponent.create();

        assertThatCode(() -> component.spoticraft().start()).doesNotThrowAnyException();
    }

    @Test
    void sharesOneSpoticraftAcrossTheGraph() {
        TestComponent component = DaggerSpoticraftComponentTest_TestComponent.create();

        assertThat(component.spoticraft()).isSameAs(component.spoticraft());
    }

    @Singleton
    @Component(modules = TestPlatformModule.class)
    interface TestComponent extends SpoticraftComponent {}

    @Module
    interface TestPlatformModule {
        @Provides
        static Platform platform() {
            return () -> "Test";
        }
    }
}
