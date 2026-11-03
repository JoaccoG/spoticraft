package io.github.joaccog.spoticraft.common.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * Spoticraft's full-screen player. It draws the current {@link LibraryState} every frame and sends what the player does
 * to the {@link LibraryStore} as intents (ADR-0005). Closing it returns to the screen it was opened from.
 */
public final class PlayerScreen extends Screen {
    private static final int TITLE_TOP = 12;
    private static final int WHITE = 0xFFFFFFFF;

    private final LibraryStore store;
    private final @Nullable Screen parent;

    PlayerScreen(LibraryStore store, @Nullable Screen parent) {
        super(Component.translatable("spoticraft.player.title"));
        this.store = store;
        this.parent = parent;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        graphics.centeredText(font, title, width / 2, TITLE_TOP, WHITE);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    LibraryState state() {
        return store.state();
    }
}
