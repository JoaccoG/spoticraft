package io.github.joaccog.spoticraft.common.ui;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/**
 * What the player can do with a track, in a small menu that opens where they right-click it. It shows over the rest of
 * the screen until they pick an entry, click anywhere else or press Escape.
 */
final class TrackMenu {
    private static final int ROW = 14;
    private static final int PADDING = 3;
    private static final int TEXT_INSET = 8;
    /** How close to the screen's edges the menu may go. */
    private static final int EDGE = 2;

    private final Font font;
    private final Consumer<LibraryIntent> dispatch;
    private final List<Entry> entries;
    private final Box box;

    /**
     * @param mouseX where the player clicked, which becomes the menu's corner
     * @param screen the screen's size, to keep the menu inside it
     */
    TrackMenu(Font font, String trackId, int mouseX, int mouseY, Box screen, Consumer<LibraryIntent> dispatch) {
        this.font = font;
        this.dispatch = dispatch;
        this.entries = List.of(
                new Entry(label("play_next"), new LibraryIntent.PlayNext(trackId)),
                new Entry(label("add_to_queue"), new LibraryIntent.AddToQueue(trackId)));
        int width = entries.stream()
                        .mapToInt(entry -> font.width(entry.label()))
                        .max()
                        .orElse(0)
                + 2 * TEXT_INSET;
        int height = entries.size() * ROW + 2 * PADDING;
        int x = Math.max(EDGE, Math.min(mouseX, screen.right() - EDGE - width));
        int y = mouseY + height > screen.bottom() - EDGE ? Math.max(EDGE, mouseY - height) : mouseY;
        this.box = new Box(x, y, width, height);
    }

    /** Draws the menu above everything drawn before it. */
    void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.nextStratum();
        Paint.panel(graphics, box.x(), box.y(), box.width(), box.height(), Theme.MENU);
        for (int place = 0; place < entries.size(); place++) {
            Box row = row(place);
            if (row.contains(mouseX, mouseY)) {
                graphics.fill(row.x(), row.y(), row.right(), row.bottom(), Theme.SELECTED);
            }
            int textY = row.y() + (ROW - font.lineHeight) / 2 + 1;
            graphics.text(font, entries.get(place).label(), row.x() + TEXT_INSET - 1, textY, Theme.TEXT, false);
        }
    }

    /**
     * Carries out the entry under a click.
     *
     * @return whether the click landed on the menu
     */
    boolean click(double mouseX, double mouseY) {
        for (int place = 0; place < entries.size(); place++) {
            if (row(place).contains(mouseX, mouseY)) {
                dispatch.accept(entries.get(place).intent());
                return true;
            }
        }
        return box.contains(mouseX, mouseY);
    }

    private Box row(int place) {
        return new Box(box.x() + 1, box.y() + PADDING + place * ROW, box.width() - 2, ROW);
    }

    private static Component label(String entry) {
        return Component.translatable("spoticraft.player.menu." + entry);
    }

    /** Opens the menu for a track where the player right-clicked it. */
    @FunctionalInterface
    interface Opener {
        void open(String trackId, double mouseX, double mouseY);
    }

    private record Entry(Component label, LibraryIntent intent) {}
}
