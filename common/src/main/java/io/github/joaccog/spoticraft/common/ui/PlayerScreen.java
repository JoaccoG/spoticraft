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
    private final LibraryStore store;
    private final @Nullable Screen parent;
    private PlayerLayout layout = PlayerLayout.of(0, 0);

    PlayerScreen(LibraryStore store, @Nullable Screen parent) {
        super(Component.translatable("spoticraft.player.title"));
        this.store = store;
        this.parent = parent;
    }

    @Override
    protected void init() {
        layout = PlayerLayout.of(width, height);
        addRenderableWidget(new Sidebar(layout.sidebar(), font));
        addRenderableWidget(new TrackList(
                layout.main().inset(6),
                font,
                store::state,
                trackId -> store.dispatch(new LibraryIntent.PlayTrack(trackId))));
    }

    /** The blurred game, dimmed, with the player's panels over it. Widgets draw on top. */
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(0, 0, width, height, Theme.BACKDROP);
        panel(graphics, layout.sidebar(), Theme.PANEL);
        panel(graphics, layout.main(), Theme.PANEL);
        panel(graphics, layout.bar(), Theme.BAR);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    LibraryState state() {
        return store.state();
    }

    private static void panel(GuiGraphicsExtractor graphics, Box box, int fill) {
        Paint.panel(graphics, box.x(), box.y(), box.width(), box.height(), fill);
    }
}
