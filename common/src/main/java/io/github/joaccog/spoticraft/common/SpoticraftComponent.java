package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.api.event.EventBus;
import io.github.joaccog.spoticraft.common.ui.MenuButtons;
import io.github.joaccog.spoticraft.common.ui.PlayerKeys;
import io.github.joaccog.spoticraft.common.ui.PlayerScreens;

/**
 * The bindings every platform's Dagger component exposes (ADR-0003). Each loader declares a
 * {@code @Component} that extends this interface and adds its own modules.
 */
public interface SpoticraftComponent {
    Spoticraft spoticraft();

    EventBus eventBus();

    /** The reload listener each loader registers for the client's resources. */
    CatalogReloader catalogReloader();

    /** What each loader asks before the game picks its music. */
    GameMusic gameMusic();

    /** The client commands each loader registers. */
    PlayerCommands playerCommands();

    /** Opens the player from the key and the menu buttons each loader adds. */
    PlayerScreens playerScreens();

    /** The keys each loader registers and ticks. */
    PlayerKeys playerKeys();

    /** The button each loader adds to the title screen and the pause menu. */
    MenuButtons menuButtons();
}
