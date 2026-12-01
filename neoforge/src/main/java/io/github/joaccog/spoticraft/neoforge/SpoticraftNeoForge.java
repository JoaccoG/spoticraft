package io.github.joaccog.spoticraft.neoforge;

import io.github.joaccog.spoticraft.common.CatalogReloader;
import io.github.joaccog.spoticraft.common.GameMusic;
import io.github.joaccog.spoticraft.common.Spoticraft;
import io.github.joaccog.spoticraft.common.ui.MenuButtons;
import io.github.joaccog.spoticraft.common.ui.PlayerKeys;
import io.github.joaccog.spoticraft.common.ui.PlayerScreens;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/** NeoForge client entry point. Spoticraft is client-only, so it never loads on a dedicated server. */
@Mod(value = Spoticraft.MOD_ID, dist = Dist.CLIENT)
public final class SpoticraftNeoForge {
    public SpoticraftNeoForge(IEventBus modBus, ModContainer container) {
        NeoForgeComponent spoticraft = DaggerNeoForgeComponent.create();
        Spoticraft mod = spoticraft.spoticraft();
        mod.start();
        // The mod list's config button opens the player on its settings.
        PlayerScreens screens = spoticraft.playerScreens();
        container.registerExtensionPoint(
                IConfigScreenFactory.class, (IConfigScreenFactory) (owner, modList) -> screens.settings(modList));
        modBus.addListener((AddClientReloadListenersEvent event) ->
                event.addListener(CatalogReloader.ID, spoticraft.catalogReloader()));
        PlayerKeys keys = spoticraft.playerKeys();
        modBus.addListener((RegisterKeyMappingsEvent event) -> {
            event.registerCategory(keys.category());
            keys.mappings().forEach(event::register);
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> mod.tick());
        MenuButtons buttons = spoticraft.menuButtons();
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Init.Post event) ->
                buttons.forScreen(event.getScreen()).ifPresent(event::addListener));
        GameMusic gameMusic = spoticraft.gameMusic();
        NeoForge.EVENT_BUS.addListener((RegisterClientCommandsEvent event) ->
                event.getDispatcher().register(spoticraft.playerCommands().tree(new NeoForgeCommandFeedback())));
        NeoForge.EVENT_BUS.addListener((SelectMusicEvent event) -> event.setMusic(gameMusic.select(event.getMusic())));
    }
}
