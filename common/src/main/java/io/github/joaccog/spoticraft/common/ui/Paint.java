package io.github.joaccog.spoticraft.common.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Drawing helpers the player's components share, in GUI pixels. */
final class Paint {
    private static final String ELLIPSIS = "…";
    private static final int CHIP_PADDING = 3;

    private Paint() {}

    /** A panel: a translucent fill with a thin light border. */
    static void panel(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int fill) {
        graphics.fill(x, y, x + width, y + height, fill);
        graphics.outline(x, y, width, height, Theme.BORDER);
    }

    /** A mood chip: the label in the mood's colour over a faint tint of it, with a border. Returns its width. */
    static int chip(GuiGraphicsExtractor graphics, Font font, String label, int x, int y, int color) {
        int width = font.width(label) + 2 * CHIP_PADDING;
        int height = font.lineHeight + 2;
        graphics.fill(x, y, x + width, y + height, Theme.withAlpha(color, 0x1A));
        graphics.outline(x, y, width, height, Theme.withAlpha(color, 0x8C));
        graphics.text(font, label, x + CHIP_PADDING, y + 2, color, false);
        return width;
    }

    /** The text, cut to fit the width with an ellipsis when it is too long. */
    static String fit(Font font, String text, int width) {
        if (font.width(text) <= width) {
            return text;
        }
        return font.plainSubstrByWidth(text, Math.max(0, width - font.width(ELLIPSIS))) + ELLIPSIS;
    }
}
