package io.github.joaccog.spoticraft.fabric;

import io.github.joaccog.spoticraft.common.CatalogReloader;
import io.github.joaccog.spoticraft.common.Spoticraft;
import io.github.joaccog.spoticraft.common.ui.MenuButtons;
import io.github.joaccog.spoticraft.common.ui.PlayerKeys;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.server.packs.PackType;

/** Fabric client entry point. */
public final class SpoticraftFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        FabricComponent spoticraft = DaggerFabricComponent.create();
        Spoticraft mod = spoticraft.spoticraft();
        mod.start();
        GameMusicHook.use(spoticraft.gameMusic());
        PlayerKeys keys = spoticraft.playerKeys();
        keys.mappings().forEach(KeyMappingHelper::registerKeyMapping);
        ClientTickEvents.END_CLIENT_TICK.register(client -> mod.tick());
        MenuButtons buttons = spoticraft.menuButtons();
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) ->
                buttons.forScreen(screen).ifPresent(Screens.getWidgets(screen)::add));
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) ->
                dispatcher.register(spoticraft.playerCommands().tree(new FabricCommandFeedback())));
        ResourceLoader.get(PackType.CLIENT_RESOURCES)
                .registerReloadListener(CatalogReloader.ID, spoticraft.catalogReloader());
    }
}
