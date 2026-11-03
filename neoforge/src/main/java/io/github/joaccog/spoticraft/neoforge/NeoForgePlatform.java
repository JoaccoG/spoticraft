package io.github.joaccog.spoticraft.neoforge;

import io.github.joaccog.spoticraft.common.Platform;
import jakarta.inject.Inject;
import java.nio.file.Path;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;

final class NeoForgePlatform implements Platform {
    @Inject
    NeoForgePlatform() {}

    @Override
    public String name() {
        return "NeoForge";
    }

    @Override
    public Path gameDirectory() {
        return FMLPaths.GAMEDIR.get();
    }

    @Override
    public Path configDirectory() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    public boolean development() {
        return !FMLEnvironment.isProduction();
    }
}
