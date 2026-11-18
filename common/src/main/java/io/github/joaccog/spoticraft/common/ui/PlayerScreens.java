package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.common.VanillaMusicRules;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import net.minecraft.client.Minecraft;

/** Opens Spoticraft's player. Each loader calls it from the player's key and from the menu buttons. */
@Singleton
public final class PlayerScreens {
    private final LibraryStore store;
    private final VanillaMusicRules gameMusic;
    private final PlayerView view = new PlayerView();

    @Inject
    PlayerScreens(LibraryStore store, VanillaMusicRules gameMusic) {
        this.store = store;
        this.gameMusic = gameMusic;
    }

    /** Opens the player over whatever screen is open, which it returns to when it closes. */
    public void open() {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.gui.setScreen(new PlayerScreen(store, gameMusic, view, minecraft.gui.screen()));
    }
}
