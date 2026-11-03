package io.github.joaccog.spoticraft.common;

import jakarta.inject.Inject;
import java.time.Instant;
import java.time.InstantSource;

/** The computer's clock. */
final class SystemClock implements InstantSource {
    @Inject
    SystemClock() {}

    @Override
    public Instant instant() {
        return Instant.now();
    }
}
