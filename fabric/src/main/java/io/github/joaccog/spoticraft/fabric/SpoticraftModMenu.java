package io.github.joaccog.spoticraft.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/** Mod Menu's way into Spoticraft: its config button opens the player on its settings. */
public final class SpoticraftModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> SpoticraftFabric.screens().settings(parent);
    }
}
