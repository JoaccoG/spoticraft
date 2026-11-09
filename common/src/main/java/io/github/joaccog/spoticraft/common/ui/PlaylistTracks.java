package io.github.joaccog.spoticraft.common.ui;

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
 * on through the playlist, leaving out the tracks the library no longer has.
 */
final class PlaylistTracks extends AbstractWidget {
    private static final int SCROLLBAR = 3;
    private static final int SCROLL_STEP = PlaylistRows.TRACK_HEIGHT * 3;

    private final Font font;
    private final Supplier<LibraryState> state;
    private final String playlistId;
    private final Consumer<LibraryIntent> dispatch;
    private double scroll;

    private @Nullable LibraryState shownState;
    private PlaylistRows rows = new PlaylistRows(List.of());

    PlaylistTracks(
            Box box, Font font, Supplier<LibraryState> state, String playlistId, Consumer<LibraryIntent> dispatch) {
        super(box.x(), box.y(), box.width(), box.height(), Component.translatable("spoticraft.player.playlists"));
        this.font = font;
        this.state = state;
        this.playlistId = playlistId;
        this.dispatch = dispatch;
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
            boolean hovered = list.contains(mouseX, mouseY) && box.contains(mouseX, mouseY);
            columns.drawTrack(graphics, font, box, cells(row), hovered && row.available());
        }
        graphics.disableScissor();
        drawScrollbar(graphics, list, current.height());
    }

    private static TrackColumns.Cells cells(Row row) {
        return new TrackColumns.Cells(
                String.valueOf(row.place() + 1),
                row.title(),
                row.composers(),
                row.moods(),
                row.playing(),
                row.available());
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
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        Row row = rowAt(event.y());
        if (row != null && row.available() && !row.playing()) {
            dispatch.accept(new LibraryIntent.PlayFrom(rows().playable(), row.playablePlace()));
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
