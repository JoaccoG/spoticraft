package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.common.Preferences;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.Nullable;

/** Opens Spoticraft's player. Each loader calls it from the player's key and from the menu buttons. */
@Singleton
public final class PlayerScreens {
    private final LibraryStore store;
    private final CoverArt covers;
    private final Preferences preferences;
    private final PlayerView view = new PlayerView();

    @Inject
    PlayerScreens(LibraryStore store, CoverArt covers, Preferences preferences) {
        this.store = store;
        this.covers = covers;
        this.preferences = preferences;
    }

    /** Opens the player over whatever screen is open, which it returns to when it closes. */
    public void open() {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.gui.setScreen(new PlayerScreen(store, covers, preferences, view, minecraft.gui.screen()));
    }

    /**
     * The player showing its settings, for the list of mods of each loader. It returns to that list when it closes.
     */
    public Screen settings(@Nullable Screen parent) {
        view.openSettings();
        return new PlayerScreen(store, covers, preferences, view, parent);
    }
}
