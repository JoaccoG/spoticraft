package io.github.joaccog.spoticraft.fabric;

import net.fabricmc.api.ClientModInitializer;

/** Fabric client entry point. */
public final class SpoticraftFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        DaggerFabricComponent.create().spoticraft().start();
    }
}
