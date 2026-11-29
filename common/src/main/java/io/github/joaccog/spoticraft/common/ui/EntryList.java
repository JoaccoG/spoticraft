package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.common.ui.LibraryEntries.Entry;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * A list of albums, composers or playlists, one row each with its cover, name and what it holds. A click opens the
 * row's page.
 */
final class EntryList extends AbstractWidget {
    static final int ROW_HEIGHT = 24;
    private static final int COVER = 18;
    private static final int SCROLLBAR = 3;
    private static final int SCROLL_STEP = ROW_HEIGHT * 2;

    private final Font font;
    private final CoverArt covers;
    private final Supplier<List<Entry>> entries;
    private final Supplier<String> query;
    private final Component empty;
    private final Consumer<TrackCollection> open;
    private double scroll;

    /**
     * @param entries the rows as they are now, searched as the field asks
     * @param empty what the list says when it has no rows and nothing is searched
     */
    EntryList(
            Box box,
            Font font,
            CoverArt covers,
            Supplier<List<Entry>> entries,
            Supplier<String> query,
            Component empty,
            Consumer<TrackCollection> open) {
        super(box.x(), box.y(), box.width(), box.height(), Component.translatable("spoticraft.player.library"));
        this.font = font;
        this.covers = covers;
        this.entries = entries;
        this.query = query;
        this.empty = empty;
        this.open = open;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        List<Entry> shown = entries.get();
        int contentHeight = shown.size() * ROW_HEIGHT;
        scroll = Math.clamp(scroll, 0, Math.max(0, contentHeight - height));
        if (shown.isEmpty()) {
            String typed = query.get().strip();
            Component text = typed.isEmpty() ? empty : Component.translatable("spoticraft.player.search.none", typed);
            int y = getY() + 20;
            for (var line : font.split(text, width - 16)) {
                graphics.centeredText(font, line, getX() + width / 2, y, Theme.TEXT_MUTED);
                y += font.lineHeight + 1;
            }
            return;
        }
        graphics.enableScissor(getX(), getY(), getRight(), getBottom());
        int first = (int) scroll / ROW_HEIGHT;
        for (int index = first; index < shown.size(); index++) {
            int y = getY() + index * ROW_HEIGHT - (int) scroll;
            if (y >= getBottom()) {
                break;
            }
            Box row = new Box(getX(), y, width - SCROLLBAR - 2, ROW_HEIGHT);
            drawEntry(graphics, shown.get(index), row, isMouseOver(mouseX, mouseY) && row.contains(mouseX, mouseY));
        }
        graphics.disableScissor();
        drawScrollbar(graphics, contentHeight);
    }

    private void drawEntry(GuiGraphicsExtractor graphics, Entry entry, Box row, boolean hovered) {
        if (hovered) {
            graphics.fill(row.x(), row.y() + 1, row.right(), row.bottom() - 1, Theme.HOVER);
        }
        int coverX = row.x() + 2;
        int coverY = row.y() + (row.height() - COVER) / 2;
        Identifier cover = entry.tracks().isEmpty() ? null : covers.ofAlbum(entry.tracks());
        if (cover != null) {
            CoverArt.draw(graphics, cover, coverX, coverY, COVER);
        } else {
            graphics.fill(coverX, coverY, coverX + COVER, coverY + COVER, Theme.withAlpha(Theme.ACCENT, 0x40));
            Icon.NOTE.drawCentered(graphics, coverX, coverY, COVER, COVER, Theme.ACCENT);
        }
        graphics.outline(coverX, coverY, COVER, COVER, Theme.BORDER);
        int textX = coverX + COVER + 6;
        int textWidth = row.right() - textX - 2;
        graphics.text(font, Paint.fit(font, entry.title(), textWidth), textX, row.y() + 3, Theme.TEXT, false);
        graphics.text(font, Paint.fit(font, entry.detail(), textWidth), textX, row.y() + 13, Theme.TEXT_FAINT, false);
    }

    private void drawScrollbar(GuiGraphicsExtractor graphics, int contentHeight) {
        if (contentHeight <= height) {
            return;
        }
        int x = getRight() - SCROLLBAR;
        int thumb = Math.max(12, height * height / contentHeight);
        int top = getY() + (int) ((height - thumb) * scroll / (contentHeight - height));
        graphics.fill(x, getY(), x + SCROLLBAR, getBottom(), Theme.DIVIDER);
        graphics.fill(x, top, x + SCROLLBAR, top + thumb, Theme.withAlpha(Theme.TEXT, 0x40));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!isMouseOver(mouseX, mouseY)) {
            return false;
        }
        scroll -= scrollY * SCROLL_STEP;
        return true;
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        Entry entry = entryAt(event.y());
        if (entry != null) {
            open.accept(entry.target());
        }
    }

    private @Nullable Entry entryAt(double screenY) {
        List<Entry> shown = entries.get();
        int index = (int) Math.floor((screenY - getY() + scroll) / ROW_HEIGHT);
        return index >= 0 && index < shown.size() ? shown.get(index) : null;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
    }
}
