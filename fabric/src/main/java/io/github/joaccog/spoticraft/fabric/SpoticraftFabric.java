package io.github.joaccog.spoticraft.fabric;

import io.github.joaccog.spoticraft.common.CatalogReloader;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.server.packs.PackType;

/** Fabric client entry point. */
public final class SpoticraftFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        FabricComponent spoticraft = DaggerFabricComponent.create();
        spoticraft.spoticraft().start();
        GameMusicHook.use(spoticraft.gameMusic());
        ResourceLoader.get(PackType.CLIENT_RESOURCES)
                .registerReloadListener(CatalogReloader.ID, spoticraft.catalogReloader());
    }
}
