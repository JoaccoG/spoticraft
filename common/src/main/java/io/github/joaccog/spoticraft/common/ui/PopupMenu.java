package io.github.joaccog.spoticraft.common.ui;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * A small menu that opens where the player right-clicks something, with what they can do with it. It shows over the
 * rest of the screen until they pick an entry, click anywhere else or press Escape. An entry can hold more entries,
 * which open beside it while the pointer rests on it.
 */
final class PopupMenu {
    private static final int ROW = 14;
    private static final int PADDING = 3;
    private static final int TEXT_INSET = 8;
    /** How close to the screen's edges the menu may go. */
    private static final int EDGE = 2;

    private final Font font;
    private final List<Entry> entries;
    private final Box screen;
    private final Box box;
    /** The entries open beside one of these, or null. */
    private @Nullable PopupMenu opened;
    /** Which entry they belong to. */
    private int openedFrom = -1;

    /**
     * @param mouseX where the player clicked, which becomes the menu's corner
     * @param screen the screen's size, to keep the menu inside it
     */
    PopupMenu(Font font, List<Entry> entries, int mouseX, int mouseY, Box screen) {
        this.font = font;
        this.entries = List.copyOf(entries);
        this.screen = screen;
        int width = width(font, entries);
        int height = entries.size() * ROW + 2 * PADDING;
        int x = Math.max(EDGE, Math.min(mouseX, screen.right() - EDGE - width));
        int y = mouseY + height > screen.bottom() - EDGE ? Math.max(EDGE, mouseY - height) : mouseY;
        this.box = new Box(x, y, width, height);
    }

    private static int width(Font font, List<Entry> entries) {
        return entries.stream()
                        .mapToInt(entry ->
                                font.width(entry.label()) + (entry.entries().isEmpty() ? 0 : 10))
                        .max()
                        .orElse(0)
                + 2 * TEXT_INSET;
    }

    /** Draws the menu above everything drawn before it, and the entries open beside it above that. */
    void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        follow(mouseX, mouseY);
        graphics.nextStratum();
        Paint.panel(graphics, box.x(), box.y(), box.width(), box.height(), Theme.MENU);
        for (int place = 0; place < entries.size(); place++) {
            Box row = row(place);
            if (row.contains(mouseX, mouseY) || place == openedFrom) {
                graphics.fill(row.x(), row.y(), row.right(), row.bottom(), Theme.SELECTED);
            }
            Entry entry = entries.get(place);
            int textY = row.y() + (ROW - font.lineHeight) / 2 + 1;
            graphics.text(font, entry.label(), row.x() + TEXT_INSET - 1, textY, Theme.TEXT, false);
            if (!entry.entries().isEmpty()) {
                Icon.CHEVRON_RIGHT.drawCentered(graphics, row.right() - 10, row.y(), 8, ROW, Theme.TEXT_MUTED);
            }
        }
        PopupMenu beside = opened;
        if (beside != null) {
            beside.draw(graphics, mouseX, mouseY);
        }
    }

    /**
     * Opens the entries of the entry under the pointer, and closes them when the pointer rests on another entry.
     * Elsewhere they stay, so the pointer can travel to them.
     */
    private void follow(int mouseX, int mouseY) {
        PopupMenu beside = opened;
        if (beside != null && beside.contains(mouseX, mouseY)) {
            return;
        }
        for (int place = 0; place < entries.size(); place++) {
            Box row = row(place);
            if (!row.contains(mouseX, mouseY)) {
                continue;
            }
            List<Entry> more = entries.get(place).entries();
            if (more.isEmpty()) {
                opened = null;
                openedFrom = -1;
            } else if (place != openedFrom) {
                int width = width(font, more);
                int x = row.right() + width <= screen.right() ? row.right() : box.x() - width;
                opened = new PopupMenu(font, more, x, row.y() - PADDING, screen);
                openedFrom = place;
            }
            return;
        }
    }

    /** Whether a point is on the menu or on the entries open beside it. */
    private boolean contains(double mouseX, double mouseY) {
        PopupMenu beside = opened;
        return box.contains(mouseX, mouseY) || (beside != null && beside.contains(mouseX, mouseY));
    }

    /**
     * Carries out the entry under a click.
     *
     * @return whether the menu stays open, which it does only for a click on an entry that holds more entries
     */
    boolean click(double mouseX, double mouseY) {
        PopupMenu beside = opened;
        if (beside != null && beside.contains(mouseX, mouseY)) {
            return beside.click(mouseX, mouseY);
        }
        for (int place = 0; place < entries.size(); place++) {
            if (row(place).contains(mouseX, mouseY)) {
                Entry entry = entries.get(place);
                entry.action().run();
                return !entry.entries().isEmpty();
            }
        }
        return false;
    }

    private Box row(int place) {
        return new Box(box.x() + 1, box.y() + PADDING + place * ROW, box.width() - 2, ROW);
    }

    /**
     * One thing the player can pick.
     *
     * @param entries the entries that open beside it, or none
     */
    record Entry(Component label, Runnable action, List<Entry> entries) {
        Entry {
            entries = List.copyOf(entries);
        }

        Entry(Component label, Runnable action) {
            this(label, action, List.of());
        }

        /** An entry that only opens more entries. */
        static Entry more(Component label, List<Entry> entries) {
            return new Entry(label, () -> {}, entries);
        }
    }
}
