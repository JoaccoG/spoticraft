package io.github.joaccog.spoticraft.fabric;

import io.github.joaccog.spoticraft.common.Platform;
import jakarta.inject.Inject;

final class FabricPlatform implements Platform {
    @Inject
    FabricPlatform() {}

    @Override
    public String name() {
        return "Fabric";
    }
}
