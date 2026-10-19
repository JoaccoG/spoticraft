package io.github.joaccog.spoticraft.fabric;

import io.github.joaccog.spoticraft.common.Spoticraft;
import net.fabricmc.api.ClientModInitializer;

/** Fabric client entry point. */
public final class SpoticraftFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Spoticraft.init();
    }
}
