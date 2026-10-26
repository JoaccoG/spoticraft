package io.github.joaccog.spoticraft.neoforge;

import io.github.joaccog.spoticraft.common.Platform;
import jakarta.inject.Inject;

final class NeoForgePlatform implements Platform {
    @Inject
    NeoForgePlatform() {}

    @Override
    public String name() {
        return "NeoForge";
    }
}
