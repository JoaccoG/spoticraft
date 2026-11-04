package io.github.joaccog.spoticraft.common.ui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * The player's sidebar: the brand, the library's views, Spoticraft's mixes and the player's playlists. Only the
 * library works for now. The rest is drawn faint and says it is coming soon when the pointer rests on it.
 */
final class Sidebar extends AbstractWidget {
    private static final int PADDING = 6;
    private static final int ROW = 13;
    private static final int SECTION_GAP = 8;

    private final Font font;
    private final List<Line> lines;

    Sidebar(Box box, Font font) {
        super(box.x(), box.y(), box.width(), box.height(), Component.translatable("spoticraft.player.library"));
        this.font = font;
        this.lines = lines();
    }

    private static List<Line> lines() {
        List<Line> lines = new ArrayList<>();
        lines.add(Line.item("spoticraft.player.library", null, true));
        lines.add(Line.item("spoticraft.player.liked", null, false));
        lines.add(Line.item("spoticraft.player.recent", null, false));
        lines.add(Line.header("spoticraft.player.mixes"));
        for (String mix : List.of("building", "exploring", "nether", "night")) {
            lines.add(Line.item("spoticraft.player.mix." + mix, "spoticraft.player.auto", false));
        }
        lines.add(Line.item("spoticraft.player.mix.favorites", null, false));
        lines.add(Line.item("spoticraft.player.mix.classics", null, false));
        lines.add(Line.header("spoticraft.player.playlists"));
        lines.add(Line.note("spoticraft.player.playlists.empty"));
        lines.add(Line.item("spoticraft.player.playlists.new", null, false));
        return List.copyOf(lines);
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int x = getX() + PADDING;
        int y = getY() + PADDING;
        int textWidth = width - 2 * PADDING;
        Icon.NOTE.draw(graphics, x, y + 1, Theme.ACCENT);
        graphics.text(font, Component.translatable("spoticraft.player.title"), x + 11, y + 1, Theme.TEXT, false);
        y += ROW + SECTION_GAP;
        int bottom = getY() + height - PADDING;
        for (Line line : lines) {
            // On a short screen the lines that do not fit are left out instead of spilling past the panel.
            int needed = line.kind() == Kind.HEADER ? ROW + SECTION_GAP / 2 : ROW;
            if (y + needed > bottom) {
                return;
            }
            if (line.kind() == Kind.HEADER) {
                y += SECTION_GAP / 2;
                graphics.text(font, line.label(), x, y, Theme.TEXT_FAINT, false);
                y += ROW;
                continue;
            }
            if (line.kind() == Kind.NOTE) {
                graphics.text(
                        font, Paint.fit(font, line.label().getString(), textWidth), x, y, Theme.TEXT_FAINT, false);
                y += ROW;
                continue;
            }
            Box row = new Box(getX() + 2, y - 2, width - 4, ROW);
            boolean hovered = row.contains(mouseX, mouseY);
            if (line.enabled()) {
                graphics.fill(row.x(), row.y(), row.right(), row.bottom(), Theme.SELECTED);
            } else if (hovered) {
                graphics.setTooltipForNextFrame(
                        font, Component.translatable("spoticraft.player.soon", line.label()), mouseX, mouseY);
            }
            int tagWidth = 0;
            Component tag = line.tag();
            if (tag != null) {
                tagWidth = font.width(tag) + 4;
                graphics.text(font, tag, row.right() - PADDING + 2 - font.width(tag), y, Theme.TEXT_FAINT, false);
            }
            int color = line.enabled() ? Theme.TEXT : Theme.TEXT_MUTED;
            graphics.text(font, Paint.fit(font, line.label().getString(), textWidth - tagWidth), x, y, color, false);
            y += ROW;
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
    }

    private enum Kind {
        HEADER,
        NOTE,
        ITEM
    }

    private record Line(
            Kind kind, Component label, @Nullable Component tag, boolean enabled) {
        static Line header(String key) {
            return new Line(Kind.HEADER, Component.translatable(key), null, false);
        }

        static Line note(String key) {
            return new Line(Kind.NOTE, Component.translatable(key), null, false);
        }

        static Line item(String key, @Nullable String tag, boolean enabled) {
            return new Line(
                    Kind.ITEM, Component.translatable(key), tag == null ? null : Component.translatable(tag), enabled);
        }
    }
}
