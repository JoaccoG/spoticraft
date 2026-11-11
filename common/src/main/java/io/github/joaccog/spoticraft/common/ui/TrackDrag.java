package io.github.joaccog.spoticraft.common.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.jspecify.annotations.Nullable;

/**
 * A track the player drags out of a list, to drop it on a playlist in the sidebar. The lists start and end it, the
 * sidebar marks the playlist under it, and the screen draws it under the pointer. Used only on the render thread.
 */
final class TrackDrag {
    private @Nullable String trackId;
    private String title = "";

    /** Starts dragging a track. */
    void start(String trackId, String title) {
        this.trackId = trackId;
        this.title = title;
    }

    /** The ID of the track dragged, or null while none is. */
    @Nullable
    String trackId() {
        return trackId;
    }

    /** Stops dragging, wherever the track is. */
    void end() {
        trackId = null;
    }

    /** Draws the dragged track's title beside the pointer, above everything else. */
    void draw(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
        if (trackId == null) {
            return;
        }
        graphics.nextStratum();
        String shown = Paint.fit(font, title, 140);
        int x = mouseX + 8;
        int y = mouseY + 4;
        Paint.panel(graphics, x, y, font.width(shown) + 10, font.lineHeight + 6, Theme.MENU);
        graphics.text(font, shown, x + 5, y + 4, Theme.TEXT, false);
    }
}
