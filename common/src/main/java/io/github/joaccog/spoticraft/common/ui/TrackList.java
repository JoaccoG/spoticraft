package io.github.joaccog.spoticraft.common.ui;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.joaccog.spoticraft.common.ui.TrackRows.AlbumRow;
import io.github.joaccog.spoticraft.common.ui.TrackRows.Row;
import io.github.joaccog.spoticraft.common.ui.TrackRows.TrackRow;
import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.catalog.Track;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * The library's tracks, grouped by album, in a scrolling list that draws only the rows in view (ADR-0005). Clicking a
 * track plays it and goes on through the tracks listed, the search's results while searching, folded albums included.
 * Right-clicking a track opens what else can be done with it. Clicking an album's header folds its tracks away or
 * brings them back.
 */
final class TrackList extends AbstractWidget {
    private static final int HEADER = 14;
    private static final int SCROLLBAR = 3;
    private static final int SCROLL_STEP = TrackRows.TRACK_HEIGHT * 3;
    private static final int COVER = 16;

    private final Font font;
    private final Supplier<LibraryState> state;
    private final Supplier<String> query;
    private final BiConsumer<String, List<String>> play;
    private final TrackMenu.Opener menu;
    private final Set<String> collapsed = new HashSet<>();
    private double scroll;

    private @Nullable LibraryState shownState;
    private String shownQuery = "";
    private TrackRows rows = new TrackRows(List.of());
    /** The IDs of the tracks listed, in the order they show. */
    private List<String> listed = List.of();

    private boolean stale = true;

    /**
     * @param play what to do with the ID of a track the player clicks and the IDs of the tracks listed
     * @param menu opens the menu of a track the player right-clicks
     */
    TrackList(
            Box box,
            Font font,
            Supplier<LibraryState> state,
            Supplier<String> query,
            BiConsumer<String, List<String>> play,
            TrackMenu.Opener menu) {
        super(box.x(), box.y(), box.width(), box.height(), Component.translatable("spoticraft.player.library"));
        this.font = font;
        this.state = state;
        this.query = query;
        this.play = play;
        this.menu = menu;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        TrackRows current = rows();
        Box list = listBox();
        scroll = Math.clamp(scroll, 0, Math.max(0, current.height() - list.height()));
        Columns columns = new Columns(list);
        drawHeader(graphics, columns);
        graphics.enableScissor(list.x(), list.y(), list.right(), list.bottom());
        int offset = (int) scroll;
        for (Row row : current.between(offset, offset + list.height())) {
            int y = list.y() + row.top() - offset;
            Box box = new Box(list.x(), y, list.width() - SCROLLBAR - 2, row.height());
            boolean hovered = list.contains(mouseX, mouseY) && box.contains(mouseX, mouseY);
            switch (row) {
                case AlbumRow album -> drawAlbum(graphics, album, box, hovered);
                case TrackRow track -> drawTrack(graphics, track, box, columns, hovered);
            }
        }
        graphics.disableScissor();
        drawScrollbar(graphics, list, current.height());
        if (current.rows().isEmpty() && !shownQuery.isBlank()) {
            graphics.centeredText(
                    font,
                    Component.translatable("spoticraft.player.search.none", shownQuery.strip()),
                    list.x() + list.width() / 2,
                    list.y() + 20,
                    Theme.TEXT_MUTED);
        }
    }

    private void drawHeader(GuiGraphicsExtractor graphics, Columns columns) {
        int y = getY() + 3;
        graphics.text(font, "#", columns.number() + 4, y, Theme.TEXT_FAINT, false);
        graphics.text(
                font,
                Component.translatable("spoticraft.player.column.title"),
                columns.title(),
                y,
                Theme.TEXT_FAINT,
                false);
        graphics.text(
                font,
                Component.translatable("spoticraft.player.column.composer"),
                columns.composer(),
                y,
                Theme.TEXT_FAINT,
                false);
        graphics.text(
                font,
                Component.translatable("spoticraft.player.column.mood"),
                columns.moods(),
                y,
                Theme.TEXT_FAINT,
                false);
        graphics.horizontalLine(getX(), getX() + width - 1, getY() + HEADER - 2, Theme.DIVIDER);
    }

    private void drawAlbum(GuiGraphicsExtractor graphics, AlbumRow album, Box box, boolean hovered) {
        if (hovered) {
            graphics.fill(box.x(), box.y() + 2, box.right(), box.bottom() - 2, Theme.HOVER);
        }
        Icon chevron = album.open() ? Icon.CHEVRON_DOWN : Icon.CHEVRON_RIGHT;
        chevron.drawCentered(graphics, box.x() + 2, box.y(), 8, box.height(), Theme.TEXT_MUTED);
        int coverX = box.x() + 13;
        int coverY = box.y() + (box.height() - COVER) / 2;
        graphics.fill(coverX, coverY, coverX + COVER, coverY + COVER, Theme.withAlpha(Theme.ACCENT, 0x40));
        graphics.outline(coverX, coverY, COVER, COVER, Theme.BORDER);
        Icon.NOTE.drawCentered(graphics, coverX, coverY, COVER, COVER, Theme.ACCENT);
        int textX = coverX + COVER + 6;
        Component title = album.title() == null
                ? Component.translatable("spoticraft.player.no_album")
                : Component.literal(album.title());
        int titleY = box.y() + (box.height() - font.lineHeight) / 2;
        graphics.text(font, title, textX, titleY, Theme.TEXT, false);
        String meta = (album.year() == null ? "" : album.year() + " · ")
                + (album.composers().isEmpty() ? "" : album.composers() + " · ")
                + Component.translatable(
                                album.trackCount() == 1 ? "spoticraft.player.track" : "spoticraft.player.tracks",
                                album.trackCount())
                        .getString();
        int metaX = textX + font.width(title) + 8;
        graphics.text(font, Paint.fit(font, meta, box.right() - metaX), metaX, titleY, Theme.TEXT_FAINT, false);
    }

    private void drawTrack(GuiGraphicsExtractor graphics, TrackRow track, Box box, Columns columns, boolean hovered) {
        if (track.playing()) {
            graphics.fill(box.x(), box.y(), box.right(), box.bottom(), Theme.NOW_FILL);
            graphics.outline(box.x(), box.y(), box.width(), box.height(), Theme.NOW_BORDER);
        } else if (hovered) {
            graphics.fill(box.x(), box.y(), box.right(), box.bottom(), Theme.HOVER);
        }
        int textY = box.y() + (box.height() - font.lineHeight) / 2 + 1;
        if (track.playing()) {
            Icon.NOTE.drawCentered(graphics, columns.number(), box.y(), 16, box.height(), Theme.ACCENT);
        } else if (hovered) {
            Icon.PLAY.drawCentered(graphics, columns.number(), box.y(), 16, box.height(), Theme.LIGHT);
        } else {
            String number = String.valueOf(track.number());
            graphics.text(font, number, columns.number() + 8 - font.width(number) / 2, textY, Theme.TEXT_FAINT, false);
        }
        int titleColor = track.playing() ? Theme.NOW_TEXT : Theme.TEXT;
        graphics.text(
                font,
                Paint.fit(font, track.title(), columns.composer() - columns.title() - 6),
                columns.title(),
                textY,
                titleColor,
                false);
        graphics.text(
                font,
                Paint.fit(font, track.composers(), columns.moods() - columns.composer() - 6),
                columns.composer(),
                textY,
                Theme.TEXT_MUTED,
                false);
        int chipX = columns.moods();
        for (String mood : track.moods()) {
            if (chipX + font.width(mood) + 6 > box.right()) {
                break;
            }
            chipX += Paint.chip(graphics, font, mood, chipX, box.y() + 1, Theme.mood(mood)) + 3;
        }
    }

    private void drawScrollbar(GuiGraphicsExtractor graphics, Box list, int contentHeight) {
        if (contentHeight <= list.height()) {
            return;
        }
        int x = list.right() - SCROLLBAR;
        int thumb = Math.max(12, list.height() * list.height() / contentHeight);
        int travel = list.height() - thumb;
        int top = list.y() + (int) (travel * scroll / (contentHeight - list.height()));
        graphics.fill(x, list.y(), x + SCROLLBAR, list.bottom(), Theme.DIVIDER);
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
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT
                && isMouseOver(event.x(), event.y())
                && rowAt(event.y()) instanceof TrackRow track) {
            menu.open(track.trackId(), event.x(), event.y());
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        Row row = rowAt(event.y());
        switch (row) {
            case AlbumRow album -> {
                if (!collapsed.remove(album.key())) {
                    collapsed.add(album.key());
                }
                stale = true;
            }
            case TrackRow track -> {
                if (!track.playing()) {
                    rows();
                    play.accept(track.trackId(), listed);
                }
            }
            case null -> {}
        }
    }

    /** The row under a height on the screen, if any. */
    @Nullable
    Row rowAt(double screenY) {
        Box list = listBox();
        if (screenY < list.y() || screenY >= list.bottom()) {
            return null;
        }
        return rows().at((int) (screenY - list.y() + scroll));
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
    }

    /**
     * The rows for the current state and search, rebuilt only when one of them or the folded albums change. The store
     * swaps in a new snapshot on every change, so comparing references tells a change apart without walking the whole
     * library. While searching, every album with a match shows its tracks.
     */
    @SuppressWarnings("ReferenceEquality")
    private TrackRows rows() {
        LibraryState current = state.get();
        String typed = query.get();
        if (stale || current != shownState || !typed.equals(shownQuery)) {
            boolean searching = !typed.isBlank();
            LibraryState matching = current.withAlbums(SearchFilter.apply(current.albums(), typed));
            rows = TrackRows.of(matching, searching ? Set.of() : Set.copyOf(collapsed));
            listed = matching.albums().stream()
                    .map(AlbumGroup::tracks)
                    .flatMap(List::stream)
                    .map(Track::id)
                    .toList();
            if (!typed.equals(shownQuery)) {
                scroll = 0;
            }
            shownState = current;
            shownQuery = typed;
            stale = false;
        }
        return rows;
    }

    private Box listBox() {
        return new Box(getX(), getY() + HEADER, width, Math.max(0, height - HEADER));
    }

    /** Where each column starts, in screen pixels. */
    private record Columns(int number, int title, int composer, int moods) {
        Columns(Box list) {
            this(list.x(), list.x() + 22, list.x() + list.width() * 45 / 100, list.x() + list.width() * 66 / 100);
        }
    }
}
