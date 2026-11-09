package io.github.joaccog.spoticraft.common.ui;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/**
 * The columns of a list of tracks: number, title, composer and mood. Every list of tracks draws its header and its
 * tracks through them, so they line up the same everywhere.
 *
 * @param number where the number column starts, in screen pixels
 * @param title where the title column starts
 * @param composer where the composer column starts
 * @param moods where the mood column starts
 */
record TrackColumns(int number, int title, int composer, int moods) {
    /** The height of the header row. */
    static final int HEADER = 14;

    /** The columns of a list as wide as the box. */
    static TrackColumns of(Box list) {
        return new TrackColumns(
                list.x(), list.x() + 22, list.x() + list.width() * 45 / 100, list.x() + list.width() * 66 / 100);
    }

    /** Draws the header row at the top of the box, with a line under it. */
    void drawHeader(GuiGraphicsExtractor graphics, Font font, Box box) {
        int y = box.y() + 3;
        graphics.text(font, "#", number + 4, y, Theme.TEXT_FAINT, false);
        graphics.text(
                font, Component.translatable("spoticraft.player.column.title"), title, y, Theme.TEXT_FAINT, false);
        graphics.text(
                font,
                Component.translatable("spoticraft.player.column.composer"),
                composer,
                y,
                Theme.TEXT_FAINT,
                false);
        graphics.text(font, Component.translatable("spoticraft.player.column.mood"), moods, y, Theme.TEXT_FAINT, false);
        graphics.horizontalLine(box.x(), box.right() - 1, box.y() + HEADER - 2, Theme.DIVIDER);
    }

    /** Draws a track's row: the playing track stands out, and a hovered one shows that a click plays it. */
    void drawTrack(GuiGraphicsExtractor graphics, Font font, Box box, Cells track, boolean hovered) {
        if (!track.available()) {
            drawUnavailable(graphics, font, box, track);
            return;
        }
        if (track.playing()) {
            graphics.fill(box.x(), box.y(), box.right(), box.bottom(), Theme.NOW_FILL);
            graphics.outline(box.x(), box.y(), box.width(), box.height(), Theme.NOW_BORDER);
        } else if (hovered) {
            graphics.fill(box.x(), box.y(), box.right(), box.bottom(), Theme.HOVER);
        }
        int textY = box.y() + (box.height() - font.lineHeight) / 2 + 1;
        if (track.playing()) {
            Icon.NOTE.drawCentered(graphics, number, box.y(), 16, box.height(), Theme.ACCENT);
        } else if (hovered) {
            Icon.PLAY.drawCentered(graphics, number, box.y(), 16, box.height(), Theme.LIGHT);
        } else {
            String label = track.label();
            graphics.text(font, label, number + 8 - font.width(label) / 2, textY, Theme.TEXT_FAINT, false);
        }
        int titleColor = track.playing() ? Theme.NOW_TEXT : Theme.TEXT;
        graphics.text(font, Paint.fit(font, track.title(), composer - title - 6), title, textY, titleColor, false);
        graphics.text(
                font,
                Paint.fit(font, track.composers(), moods - composer - 6),
                composer,
                textY,
                Theme.TEXT_MUTED,
                false);
        int chipX = moods;
        for (String mood : track.moods()) {
            if (chipX + font.width(mood) + 6 > box.right()) {
                break;
            }
            chipX += Paint.chip(graphics, font, mood, chipX, box.y() + 1, Theme.mood(mood)) + 3;
        }
    }

    /** Draws, faint, a track the library no longer has, which a click cannot play. */
    private void drawUnavailable(GuiGraphicsExtractor graphics, Font font, Box box, Cells track) {
        int textY = box.y() + (box.height() - font.lineHeight) / 2 + 1;
        String label = track.label();
        graphics.text(font, label, number + 8 - font.width(label) / 2, textY, Theme.TEXT_FAINT, false);
        graphics.text(
                font, Paint.fit(font, track.title(), composer - title - 6), title, textY, Theme.TEXT_FAINT, false);
        Component unavailable = Component.translatable("spoticraft.player.unavailable");
        graphics.text(
                font,
                Paint.fit(font, unavailable.getString(), moods - composer - 6),
                composer,
                textY,
                Theme.TEXT_FAINT,
                false);
    }

    /**
     * What a track's row shows.
     *
     * @param label what shows in the number column, such as its place in the album
     * @param moods the IDs of its mood tags
     * @param playing whether it is the track that plays
     * @param available whether the library has the track, so it can play
     */
    record Cells(String label, String title, String composers, List<String> moods, boolean playing, boolean available) {
        Cells {
            moods = List.copyOf(moods);
        }
    }
}
