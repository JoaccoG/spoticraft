package io.github.joaccog.spoticraft.common.ui;

import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.Optional;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

/**
 * The button that opens the player from the title screen and the pause menu. It sits in the top left corner, away from
 * the game's buttons and those other mods add. Each loader adds it when one of those screens is built.
 */
@Singleton
public final class MenuButtons {
    private static final int MARGIN = 4;
    private static final int SIZE = 20;

    private final PlayerScreens screens;

    @Inject
    MenuButtons(PlayerScreens screens) {
        this.screens = screens;
    }

    /** The button for a screen that is being built, or empty when the screen gets none. */
    public Optional<Button> forScreen(Screen screen) {
        boolean wanted =
                screen instanceof TitleScreen || (screen instanceof PauseScreen pause && pause.showsPauseMenu());
        if (!wanted) {
            return Optional.empty();
        }
        Component label = Component.translatable("spoticraft.menu.open");
        return Optional.of(Button.builder(Component.literal("♪"), button -> screens.open())
                .bounds(MARGIN, MARGIN, SIZE, SIZE)
                .tooltip(Tooltip.create(label))
                .createNarration(narration -> label.copy())
                .build());
    }
}
