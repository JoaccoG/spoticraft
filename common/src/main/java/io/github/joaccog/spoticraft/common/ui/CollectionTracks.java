package io.github.joaccog.spoticraft.common.ui;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.joaccog.spoticraft.common.ui.CollectionRows.Row;
import java.time.Instant;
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
 * A collection's tracks, such as a playlist's, in a scrolling list with the same columns as the library's. Clicking a
 * track plays it and goes on through the collection, leaving out the tracks the library no longer has. A track can be
 * dragged to another place when the collection lets it, its cross takes it out when the collection has one, and it
 * can be dragged out of the list onto a playlist in the sidebar. Right-clicking a track opens what else can be done
 * with it.
 */
final class CollectionTracks extends AbstractWidget {
    private static final int SCROLLBAR = 3;
    private static final int SCROLL_STEP = CollectionRows.TRACK_HEIGHT * 3;
    private static final int REMOVE = 12;
    /** How far the mouse moves a held track before it drags it rather than clicks it. */
    private static final int DRAG_START = 3;

    private final Font font;
    private final Supplier<LibraryState> state;
    private final TrackCollection collection;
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
    private CollectionRows rows = new CollectionRows(List.of(), List.of());

    CollectionTracks(
            Box box,
            Font font,
            Supplier<LibraryState> state,
            TrackCollection collection,
            Consumer<LibraryIntent> dispatch,
            TrackMenuOpener menu,
            TrackDrag drag,
            TrackDropper dropper) {
        super(box.x(), box.y(), box.width(), box.height(), Component.translatable("spoticraft.player.library"));
        this.font = font;
        this.state = state;
        this.collection = collection;
        this.dispatch = dispatch;
        this.menu = menu;
        this.drag = drag;
        this.dropper = dropper;
    }

    /** The collection it shows. */
    TrackCollection collection() {
        return collection;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        CollectionRows current = rows();
        Box list = listBox();
        scroll = Math.clamp(scroll, 0, Math.max(0, current.height() - list.height()));
        TrackColumns columns = TrackColumns.of(list);
        Box header = new Box(getX(), getY(), width, height);
        if (collection.showsPlayed()) {
            columns.drawHeader(graphics, font, header, Component.translatable("spoticraft.player.column.played"));
        } else {
            columns.drawHeader(graphics, font, header);
        }
        if (current.rows().isEmpty()) {
            graphics.centeredText(
                    font, collection.empty(), list.x() + list.width() / 2, list.y() + 20, Theme.TEXT_MUTED);
            return;
        }
        graphics.enableScissor(list.x(), list.y(), list.right(), list.bottom());
        int offset = (int) scroll;
        for (CollectionRows.Heading heading : current.headings()) {
            int y = list.y() + heading.top() - offset;
            int textY = y + (CollectionRows.TRACK_HEIGHT - font.lineHeight) / 2 + 1;
            graphics.text(font, heading.label(), list.x() + 4, textY, Theme.TEXT_FAINT, false);
            graphics.horizontalLine(
                    list.x(), list.right() - SCROLLBAR - 3, y + CollectionRows.TRACK_HEIGHT - 1, Theme.DIVIDER);
        }
        LibraryState shown = state.get();
        for (Row row : current.rows()) {
            int y = list.y() + row.top() - offset;
            if (y + CollectionRows.TRACK_HEIGHT <= list.y() || y >= list.bottom()) {
                continue;
            }
            Box box = new Box(list.x(), y, list.width() - SCROLLBAR - 2, CollectionRows.TRACK_HEIGHT);
            if (dragging && row.equals(held)) {
                graphics.outline(box.x(), box.y(), box.width(), box.height(), Theme.BORDER);
                continue;
            }
            boolean hovered = held == null && list.contains(mouseX, mouseY) && box.contains(mouseX, mouseY);
            columns.drawTrack(graphics, font, box, cells(row), hovered && row.available(), heartInset(row));
            Component removeLabel = collection.removeLabel(shown, row.place(), row.trackId());
            if (hovered && removeLabel != null) {
                drawRemove(graphics, box, removeLabel, mouseX, mouseY);
            }
        }
        Row dragged = held;
        CollectionRows.Drop drop = dragging && dragged != null && drag.trackId() == null && collection.reorderable()
                ? current.drop(dragged, offsetAt(holdY))
                : null;
        if (drop != null) {
            int lineY = list.y() + drop.line() - offset;
            graphics.fill(list.x(), lineY - 1, list.right() - SCROLLBAR - 2, lineY + 1, Theme.ACCENT);
        }
        graphics.disableScissor();
        drawScrollbar(graphics, list, current.height());
        if (dragging && dragged != null && drag.trackId() == null) {
            graphics.nextStratum();
            int height = CollectionRows.TRACK_HEIGHT;
            Box box = new Box(list.x(), (int) holdY - height / 2, list.width() - SCROLLBAR - 2, height);
            graphics.fill(box.x(), box.y(), box.right(), box.bottom(), Theme.MENU);
            graphics.outline(box.x(), box.y(), box.width(), box.height(), Theme.NOW_BORDER);
            columns.drawTrack(graphics, font, box, cells(dragged), false, heartInset(dragged));
        }
    }

    /** How far from a row's right edge its heart ends: past the cross, when the row has one. */
    private int heartInset(Row row) {
        return collection.removeLabel(state.get(), row.place(), row.trackId()) == null ? 0 : REMOVE + 2;
    }

    /** The cross that takes a hovered track out. */
    private void drawRemove(GuiGraphicsExtractor graphics, Box row, Component label, int mouseX, int mouseY) {
        Box remove = removeBox(row);
        graphics.fill(remove.x() - 2, row.y(), row.right(), row.bottom(), Theme.MENU);
        if (remove.contains(mouseX, mouseY)) {
            graphics.fill(remove.x(), remove.y(), remove.right(), remove.bottom(), Theme.SELECTED);
            graphics.setTooltipForNextFrame(font, label, mouseX, mouseY);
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
                current.blocks(row.trackId()),
                played(current, row),
                row.faint());
    }

    /** When the row's track last played, for a collection that shows it: "playing now" for the one that plays. */
    private @Nullable Component played(LibraryState current, Row row) {
        Instant at = collection.playedAt(current, row.place());
        if (at == null) {
            return null;
        }
        return row.playing()
                ? Component.translatable("spoticraft.player.played.playing")
                : PlayedAgo.of(at, Instant.now());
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
        LibraryState current = state.get();
        if (collection.removeLabel(current, row.place(), row.trackId()) != null
                && removeBox(rowBox(row)).contains(event.x(), event.y())) {
            dispatch.accept(collection.remove(current, row.place(), row.trackId()));
            return;
        }
        if (row.available()
                && TrackColumns.heartBox(rowBox(row), heartInset(row)).contains(event.x(), event.y())) {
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
        dragging |= outside || (collection.reorderable() && Math.abs(holdY - pressY) > DRAG_START);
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
        CollectionRows.Drop drop = rows().drop(row, offsetAt(event.y()));
        if (drop != null && collection.reorderable()) {
            dispatch.accept(collection.move(row.place(), drop.to(), row.trackId()));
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
                list.x(),
                list.y() + row.top() - (int) scroll,
                list.width() - SCROLLBAR - 2,
                CollectionRows.TRACK_HEIGHT);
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
    CollectionRows rows() {
        LibraryState current = state.get();
        if (current != shownState) {
            rows = CollectionRows.of(collection, current);
            shownState = current;
        }
        return rows;
    }

    private Box listBox() {
        return new Box(getX(), getY() + TrackColumns.HEADER, width, Math.max(0, height - TrackColumns.HEADER));
    }
}
