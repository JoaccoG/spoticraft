package io.github.joaccog.spoticraft.fabric;

import io.github.joaccog.spoticraft.common.Platform;
import jakarta.inject.Inject;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

final class FabricPlatform implements Platform {
    @Inject
    FabricPlatform() {}

    @Override
    public String name() {
        return "Fabric";
    }

    @Override
    public Path gameDirectory() {
        return FabricLoader.getInstance().getGameDir();
    }

    @Override
    public Path configDirectory() {
        return FabricLoader.getInstance().getConfigDir();
    }

    @Override
    public boolean development() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }
}
