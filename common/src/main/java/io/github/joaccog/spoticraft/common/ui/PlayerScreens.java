package io.github.joaccog.spoticraft.common.ui;

import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import net.minecraft.client.Minecraft;

/** Opens Spoticraft's player. Each loader calls it from the player's key and from the menu buttons. */
@Singleton
public final class PlayerScreens {
    private final LibraryStore store;
    private final CoverArt covers;
    private final PlayerView view = new PlayerView();

    @Inject
    PlayerScreens(LibraryStore store, CoverArt covers) {
        this.store = store;
        this.covers = covers;
    }

    /** Opens the player over whatever screen is open, which it returns to when it closes. */
    public void open() {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.gui.setScreen(new PlayerScreen(store, covers, view, minecraft.gui.screen()));
    }
}
