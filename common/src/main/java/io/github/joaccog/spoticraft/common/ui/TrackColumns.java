package io.github.joaccog.spoticraft.common.ui;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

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
    /** The size of a row's heart. */
    static final int HEART = 12;

    /** The columns of a list as wide as the box. */
    static TrackColumns of(Box list) {
        return new TrackColumns(
                list.x(), list.x() + 22, list.x() + list.width() * 45 / 100, list.x() + list.width() * 66 / 100);
    }

    /** Draws the header row at the top of the box, with a line under it. */
    void drawHeader(GuiGraphicsExtractor graphics, Font font, Box box) {
        drawHeader(graphics, font, box, Component.translatable("spoticraft.player.column.mood"));
    }

    /**
     * Draws the header row at the top of the box, with a line under it.
     *
     * @param last the name of the last column, which shows the moods in most lists
     */
    void drawHeader(GuiGraphicsExtractor graphics, Font font, Box box, Component last) {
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
        graphics.text(font, last, moods, y, Theme.TEXT_FAINT, false);
        graphics.horizontalLine(box.x(), box.right() - 1, box.y() + HEADER - 2, Theme.DIVIDER);
    }

    /**
     * Draws a track's row: the playing track stands out, and a hovered one shows that a click plays it. A liked track
     * shows a full heart at the end of the row, and a hovered one an empty heart that likes it. A blocked track is
     * drawn faint and never shows that it plays. A track that cannot play still says when it played, faint.
     *
     * @param heartInset how far from the row's right edge the heart ends, to leave room for another button
     */
    void drawTrack(GuiGraphicsExtractor graphics, Font font, Box box, Cells track, boolean hovered, int heartInset) {
        Box heart = heartBox(box, heartInset);
        if (!track.available()) {
            drawUnavailable(graphics, font, box, track, heart.x() - 4);
            return;
        }
        if (track.blocked()) {
            drawBlocked(graphics, font, box, track, hovered, heart.x() - 4);
        } else {
            drawPlayable(graphics, font, box, track, hovered, heart.x() - 4);
        }
        if (track.liked()) {
            Icon.HEART_FILLED.drawCentered(graphics, heart.x(), heart.y(), HEART, HEART, Theme.ACCENT);
        } else if (hovered) {
            Icon.HEART.drawCentered(graphics, heart.x(), heart.y(), HEART, HEART, Theme.TEXT_MUTED);
        }
    }

    /** Where a row's heart is, ending some way from the row's right edge. */
    static Box heartBox(Box row, int inset) {
        return new Box(row.right() - inset - HEART - 2, row.y() + (row.height() - HEART) / 2, HEART, HEART);
    }

    private void drawPlayable(
            GuiGraphicsExtractor graphics, Font font, Box box, Cells track, boolean hovered, int chipsEnd) {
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
        int titleColor = track.playing() ? Theme.NOW_TEXT : track.faint() ? Theme.TEXT_FAINT : Theme.TEXT;
        graphics.text(font, Paint.fit(font, track.title(), composer - title - 6), title, textY, titleColor, false);
        graphics.text(
                font,
                Paint.fit(font, track.composers(), moods - composer - 6),
                composer,
                textY,
                track.faint() ? Theme.TEXT_FAINT : Theme.TEXT_MUTED,
                false);
        if (track.played() != null) {
            drawPlayed(graphics, font, track, textY, chipsEnd, Theme.TEXT_MUTED);
            return;
        }
        int chipX = moods;
        for (String mood : track.moods()) {
            if (chipX + font.width(mood) + 6 > chipsEnd) {
                break;
            }
            int color = track.faint() ? Theme.TEXT_FAINT : Theme.mood(mood);
            chipX += Paint.chip(graphics, font, mood, chipX, box.y() + 1, color) + 3;
        }
    }

    /** Draws, faint and marked, a track the listener never wants to hear. */
    private void drawBlocked(
            GuiGraphicsExtractor graphics, Font font, Box box, Cells track, boolean hovered, int playedEnd) {
        if (hovered) {
            graphics.fill(box.x(), box.y(), box.right(), box.bottom(), Theme.HOVER);
        }
        int textY = box.y() + (box.height() - font.lineHeight) / 2 + 1;
        Icon.BLOCK.drawCentered(graphics, number, box.y(), 16, box.height(), Theme.TEXT_FAINT);
        graphics.text(
                font, Paint.fit(font, track.title(), composer - title - 6), title, textY, Theme.TEXT_FAINT, false);
        graphics.text(
                font,
                Paint.fit(font, track.composers(), moods - composer - 6),
                composer,
                textY,
                Theme.TEXT_FAINT,
                false);
        drawPlayed(graphics, font, track, textY, playedEnd, Theme.TEXT_FAINT);
    }

    /** Draws, faint, a track the library no longer has, which a click cannot play. */
    private void drawUnavailable(GuiGraphicsExtractor graphics, Font font, Box box, Cells track, int playedEnd) {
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
        drawPlayed(graphics, font, track, textY, playedEnd, Theme.TEXT_FAINT);
    }

    /** Says, in the mood column, when the track last played, if the list shows it. */
    private void drawPlayed(GuiGraphicsExtractor graphics, Font font, Cells track, int textY, int end, int color) {
        Component played = track.played();
        if (played != null) {
            graphics.text(font, Paint.fit(font, played.getString(), end - moods), moods, textY, color, false);
        }
    }

    /**
     * What a track's row shows.
     *
     * @param label what shows in the number column, such as its place in the album
     * @param moods the IDs of its mood tags
     * @param playing whether it is the track that plays
     * @param available whether the library has the track, so it can play
     * @param liked whether the listener likes it
     * @param blocked whether the listener never wants to hear it
     * @param played when it last played, said in place of its moods, or null to show its moods
     * @param faint whether it shows faint, as a track the list holds but does not play
     */
    record Cells(
            String label,
            String title,
            String composers,
            List<String> moods,
            boolean playing,
            boolean available,
            boolean liked,
            boolean blocked,
            @Nullable Component played,
            boolean faint) {
        Cells {
            moods = List.copyOf(moods);
        }
    }
}
