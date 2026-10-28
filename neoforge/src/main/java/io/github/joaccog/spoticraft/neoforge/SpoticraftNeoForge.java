package io.github.joaccog.spoticraft.neoforge;

import io.github.joaccog.spoticraft.common.CatalogReloader;
import io.github.joaccog.spoticraft.common.Spoticraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;

/** NeoForge client entry point. Spoticraft is client-only, so it never loads on a dedicated server. */
@Mod(value = Spoticraft.MOD_ID, dist = Dist.CLIENT)
public final class SpoticraftNeoForge {
    public SpoticraftNeoForge(IEventBus modBus) {
        NeoForgeComponent spoticraft = DaggerNeoForgeComponent.create();
        spoticraft.spoticraft().start();
        modBus.addListener((AddClientReloadListenersEvent event) ->
                event.addListener(CatalogReloader.ID, spoticraft.catalogReloader()));
    }
}
