package io.github.joaccog.spoticraft.common.ui;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.joaccog.spoticraft.common.ui.PlaylistRows.Row;
import io.github.joaccog.spoticraft.core.collections.Playlist;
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
import org.jspecify.annotations.Nullable;

/**
 * A playlist's tracks, in a scrolling list with the same columns as the library's. Clicking a track plays it and goes
 * on through the playlist, leaving out the tracks the library no longer has. A track can be dragged to another place,
 * and its cross takes it out, or dragged out of the list onto another playlist in the sidebar. Right-clicking a track
 * opens what else can be done with it.
 */
final class PlaylistTracks extends AbstractWidget {
    private static final int SCROLLBAR = 3;
    private static final int SCROLL_STEP = PlaylistRows.TRACK_HEIGHT * 3;
    private static final int REMOVE = 12;
    /** How far the mouse moves a held track before it drags it rather than clicks it. */
    private static final int DRAG_START = 3;

    private final Font font;
    private final Supplier<LibraryState> state;
    private final String playlistId;
    private final Consumer<LibraryIntent> dispatch;
    private final TrackMenuOpener menu;
    private final TrackDrag drag;
    private final TrackDropper dropper;
    private double scroll;

    /** The track the mouse holds, or null. */
    private @Nullable Row held;
    /** Where the mouse took it and where the mouse is now, as heights on the screen. */
    private double pressY;

    private double holdY;
    /** Whether the mouse moved the held track far enough to drag it. */
    private boolean dragging;

    private @Nullable LibraryState shownState;
    private PlaylistRows rows = new PlaylistRows(List.of());

    PlaylistTracks(
            Box box,
            Font font,
            Supplier<LibraryState> state,
            String playlistId,
            Consumer<LibraryIntent> dispatch,
            TrackMenuOpener menu,
            TrackDrag drag,
            TrackDropper dropper) {
        super(box.x(), box.y(), box.width(), box.height(), Component.translatable("spoticraft.player.playlists"));
        this.font = font;
        this.state = state;
        this.playlistId = playlistId;
        this.dispatch = dispatch;
        this.menu = menu;
        this.drag = drag;
        this.dropper = dropper;
    }

    /** The ID of the playlist it shows. */
    String playlistId() {
        return playlistId;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        PlaylistRows current = rows();
        Box list = listBox();
        scroll = Math.clamp(scroll, 0, Math.max(0, current.height() - list.height()));
        TrackColumns columns = TrackColumns.of(list);
        columns.drawHeader(graphics, font, new Box(getX(), getY(), width, height));
        if (current.rows().isEmpty()) {
            graphics.centeredText(
                    font,
                    Component.translatable("spoticraft.player.playlist.empty"),
                    list.x() + list.width() / 2,
                    list.y() + 20,
                    Theme.TEXT_MUTED);
            return;
        }
        graphics.enableScissor(list.x(), list.y(), list.right(), list.bottom());
        int offset = (int) scroll;
        for (Row row : current.rows()) {
            int y = list.y() + row.top() - offset;
            if (y + PlaylistRows.TRACK_HEIGHT <= list.y() || y >= list.bottom()) {
                continue;
            }
            Box box = new Box(list.x(), y, list.width() - SCROLLBAR - 2, PlaylistRows.TRACK_HEIGHT);
            if (dragging && row.equals(held)) {
                graphics.outline(box.x(), box.y(), box.width(), box.height(), Theme.BORDER);
                continue;
            }
            boolean hovered = held == null && list.contains(mouseX, mouseY) && box.contains(mouseX, mouseY);
            columns.drawTrack(graphics, font, box, cells(row), hovered && row.available(), REMOVE + 2);
            if (hovered) {
                drawRemove(graphics, box, mouseX, mouseY);
            }
        }
        Row dragged = held;
        PlaylistRows.Drop drop =
                dragging && dragged != null && drag.trackId() == null ? current.drop(dragged, offsetAt(holdY)) : null;
        if (drop != null) {
            int lineY = list.y() + drop.line() - offset;
            graphics.fill(list.x(), lineY - 1, list.right() - SCROLLBAR - 2, lineY + 1, Theme.ACCENT);
        }
        graphics.disableScissor();
        drawScrollbar(graphics, list, current.height());
        if (dragging && dragged != null && drag.trackId() == null) {
            graphics.nextStratum();
            int height = PlaylistRows.TRACK_HEIGHT;
            Box box = new Box(list.x(), (int) holdY - height / 2, list.width() - SCROLLBAR - 2, height);
            graphics.fill(box.x(), box.y(), box.right(), box.bottom(), Theme.MENU);
            graphics.outline(box.x(), box.y(), box.width(), box.height(), Theme.NOW_BORDER);
            columns.drawTrack(graphics, font, box, cells(dragged), false, REMOVE + 2);
        }
    }

    /** The cross that takes a hovered track out. */
    private void drawRemove(GuiGraphicsExtractor graphics, Box row, int mouseX, int mouseY) {
        Box remove = removeBox(row);
        graphics.fill(remove.x() - 2, row.y(), row.right(), row.bottom(), Theme.MENU);
        if (remove.contains(mouseX, mouseY)) {
            graphics.fill(remove.x(), remove.y(), remove.right(), remove.bottom(), Theme.SELECTED);
            graphics.setTooltipForNextFrame(
                    font, Component.translatable("spoticraft.player.playlist.remove"), mouseX, mouseY);
        }
        Icon.CLOSE.drawCentered(graphics, remove.x(), remove.y(), REMOVE, REMOVE, Theme.TEXT_MUTED);
    }

    private TrackColumns.Cells cells(Row row) {
        LibraryState current = state.get();
        return new TrackColumns.Cells(
                String.valueOf(row.place() + 1),
                row.title(),
                row.composers(),
                row.moods(),
                row.playing(),
                row.available(),
                current.likes(row.trackId()),
                current.blocks(row.trackId()));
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
        Row row = rowAt(event.y());
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT && isMouseOver(event.x(), event.y()) && row != null) {
            menu.open(row.trackId(), event.x(), event.y());
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        Row row = rowAt(event.y());
        if (row == null) {
            return;
        }
        if (removeBox(rowBox(row)).contains(event.x(), event.y())) {
            dispatch.accept(new LibraryIntent.RemoveFromPlaylist(playlistId, row.place(), row.trackId()));
            return;
        }
        if (row.available() && TrackColumns.heartBox(rowBox(row), REMOVE + 2).contains(event.x(), event.y())) {
            dispatch.accept(LibraryIntent.toggleLike(state.get(), row.trackId()));
            return;
        }
        // Whether it plays or moves shows once the mouse lets go.
        held = row;
        pressY = event.y();
        holdY = event.y();
        dragging = false;
    }

    /** A track dragged out of the list goes on as a track to drop on a playlist, and comes back when it returns. */
    @Override
    protected void onDrag(MouseButtonEvent event, double dx, double dy) {
        Row row = held;
        if (row == null) {
            return;
        }
        holdY = event.y();
        boolean outside = !listBox().contains(event.x(), event.y());
        dragging |= outside || Math.abs(holdY - pressY) > DRAG_START;
        if (outside && drag.trackId() == null) {
            drag.start(row.trackId(), row.title());
        } else if (!outside && drag.trackId() != null) {
            drag.end();
        }
    }

    /** Drops a dragged track where it is, or plays a held track the mouse did not move. */
    @Override
    public void onRelease(MouseButtonEvent event) {
        Row row = held;
        held = null;
        if (row == null) {
            return;
        }
        if (!dragging) {
            if (row.available() && !row.playing() && !state.get().blocks(row.trackId())) {
                dispatch.accept(new LibraryIntent.PlayFrom(rows().playable(), row.playablePlace()));
            }
            return;
        }
        dragging = false;
        if (drag.trackId() != null) {
            drag.end();
            dropper.drop(row.trackId(), event.x(), event.y());
            return;
        }
        PlaylistRows.Drop drop = rows().drop(row, offsetAt(event.y()));
        if (drop != null) {
            dispatch.accept(new LibraryIntent.MovePlaylistTrack(playlistId, row.place(), drop.to(), row.trackId()));
        }
    }

    /** How far from the top of the list a height on the screen is. */
    private int offsetAt(double screenY) {
        return (int) (screenY - listBox().y() + scroll);
    }

    /** Where a row shows on the screen. */
    private Box rowBox(Row row) {
        Box list = listBox();
        return new Box(
                list.x(), list.y() + row.top() - (int) scroll, list.width() - SCROLLBAR - 2, PlaylistRows.TRACK_HEIGHT);
    }

    /** Where the cross that takes a track out shows in its row. */
    private static Box removeBox(Box row) {
        return new Box(row.right() - REMOVE - 1, row.y() + (row.height() - REMOVE) / 2, REMOVE, REMOVE);
    }

    /** The row under a height on the screen, if any. */
    @Nullable
    Row rowAt(double screenY) {
        Box list = listBox();
        if (screenY < list.y() || screenY >= list.bottom()) {
            return null;
        }
        return rows().at(offsetAt(screenY));
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
    }

    /** The rows for the current state, rebuilt only when the store swaps in a new snapshot. */
    @SuppressWarnings("ReferenceEquality")
    PlaylistRows rows() {
        LibraryState current = state.get();
        if (current != shownState) {
            Playlist playlist = current.playlist(playlistId).orElse(null);
            rows = playlist == null ? new PlaylistRows(List.of()) : PlaylistRows.of(playlist, current);
            shownState = current;
        }
        return rows;
    }

    private Box listBox() {
        return new Box(getX(), getY() + TrackColumns.HEADER, width, Math.max(0, height - TrackColumns.HEADER));
    }
}
