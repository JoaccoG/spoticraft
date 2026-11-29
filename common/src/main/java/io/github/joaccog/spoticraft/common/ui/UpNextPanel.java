package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.common.ui.UpNextRows.Drop;
import io.github.joaccog.spoticraft.common.ui.UpNextRows.HeadingRow;
import io.github.joaccog.spoticraft.common.ui.UpNextRows.Part;
import io.github.joaccog.spoticraft.common.ui.UpNextRows.Row;
import io.github.joaccog.spoticraft.common.ui.UpNextRows.TrackRow;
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
 * Up next, in a panel beside the track list: the track playing, the tracks queued and the list's tracks still to come,
 * in a list that scrolls. Clicking a track plays it now, skipping the ones before it. Queued tracks can be dragged to
 * another place in the queue, and a queued track's cross takes it out.
 */
final class UpNextPanel extends AbstractWidget {
    private static final int PADDING = 6;
    private static final int TITLE = 18;
    private static final int COVER = 14;
    private static final int SCROLL_STEP = UpNextRows.TRACK_HEIGHT * 2;
    private static final int REMOVE = 12;
    /** How far the mouse moves a held track before it drags it rather than clicks it. */
    private static final int DRAG_START = 3;

    private final Font font;
    private final Supplier<LibraryState> state;
    private final CoverArt covers;
    private final Consumer<LibraryIntent> dispatch;
    private double scroll;

    /** The queued track the mouse holds, or null. */
    private @Nullable TrackRow held;
    /** Where the mouse took it and where the mouse is now, as heights on the screen. */
    private double pressY;

    private double holdY;
    /** Whether the mouse moved the held track far enough to drag it. */
    private boolean dragging;

    private @Nullable LibraryState shownState;
    private UpNextRows rows = new UpNextRows(List.of());

    UpNextPanel(Box box, Font font, Supplier<LibraryState> state, CoverArt covers, Consumer<LibraryIntent> dispatch) {
        super(box.x(), box.y(), box.width(), box.height(), Component.translatable("spoticraft.player.up_next"));
        this.font = font;
        this.state = state;
        this.covers = covers;
        this.dispatch = dispatch;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.text(font, getMessage(), getX() + PADDING, getY() + PADDING, Theme.TEXT, false);
        UpNextRows current = rows();
        Box list = listBox();
        scroll = Math.clamp(scroll, 0, Math.max(0, current.height() - list.height()));
        if (current.rows().isEmpty()) {
            Component empty = Component.translatable("spoticraft.player.up_next.empty");
            graphics.text(
                    font,
                    Paint.fit(font, empty.getString(), list.width()),
                    list.x(),
                    list.y() + 4,
                    Theme.TEXT_MUTED,
                    false);
            return;
        }
        graphics.enableScissor(list.x(), list.y(), list.right(), list.bottom());
        int offset = (int) scroll;
        for (Row row : current.rows()) {
            int y = list.y() + row.top() - offset;
            if (y + row.height() <= list.y() || y >= list.bottom()) {
                continue;
            }
            Box box = new Box(list.x(), y, list.width(), row.height());
            boolean hovered = held == null && list.contains(mouseX, mouseY) && box.contains(mouseX, mouseY);
            switch (row) {
                case HeadingRow heading -> drawHeading(graphics, heading, box);
                case TrackRow track
                when dragging && track.equals(held) ->
                    graphics.outline(box.x(), box.y(), box.width(), box.height(), Theme.BORDER);
                case TrackRow track -> drawTrack(graphics, track, box, hovered, mouseX, mouseY);
            }
        }
        TrackRow dragged = held;
        Drop drop = dragging && dragged != null ? current.drop(dragged, offsetAt(holdY)) : null;
        if (drop != null) {
            int lineY = list.y() + drop.line() - offset;
            graphics.fill(list.x(), lineY - 1, list.right(), lineY + 1, Theme.ACCENT);
        }
        graphics.disableScissor();
        if (dragging && dragged != null) {
            graphics.nextStratum();
            Box box = new Box(list.x(), (int) holdY - dragged.height() / 2, list.width(), dragged.height());
            graphics.fill(box.x() - 2, box.y(), box.right() + 2, box.bottom(), Theme.MENU);
            graphics.outline(box.x() - 2, box.y(), box.width() + 4, box.height(), Theme.NOW_BORDER);
            drawTrack(graphics, dragged, box, false, mouseX, mouseY);
        }
    }

    private void drawHeading(GuiGraphicsExtractor graphics, HeadingRow heading, Box box) {
        Component title = Component.translatable("spoticraft.player.up_next." + key(heading.part()));
        graphics.text(
                font,
                Paint.fit(font, title.getString(), box.width()),
                box.x(),
                box.bottom() - font.lineHeight - 2,
                Theme.TEXT_FAINT,
                false);
    }

    private void drawTrack(
            GuiGraphicsExtractor graphics, TrackRow track, Box box, boolean hovered, int mouseX, int mouseY) {
        boolean playing = track.part() == Part.NOW_PLAYING;
        if (hovered && !playing) {
            graphics.fill(box.x() - 2, box.y(), box.right() + 2, box.bottom(), Theme.HOVER);
        }
        int coverY = box.y() + (box.height() - COVER) / 2;
        Identifier cover = covers.of(track.trackId());
        if (cover != null) {
            CoverArt.draw(graphics, cover, box.x(), coverY, COVER);
        } else {
            graphics.fill(box.x(), coverY, box.x() + COVER, coverY + COVER, Theme.withAlpha(Theme.ACCENT, 0x40));
            Icon.NOTE.drawCentered(graphics, box.x(), coverY, COVER, COVER, Theme.ACCENT);
        }
        graphics.outline(box.x(), coverY, COVER, COVER, Theme.BORDER);
        int textX = box.x() + COVER + 5;
        boolean removable = hovered && track.part() == Part.QUEUED;
        int textWidth = box.right() - textX - (removable ? REMOVE + 2 : 0);
        if (removable) {
            Box remove = removeBox(box);
            if (remove.contains(mouseX, mouseY)) {
                graphics.fill(remove.x(), remove.y(), remove.right(), remove.bottom(), Theme.SELECTED);
                graphics.setTooltipForNextFrame(
                        font, Component.translatable("spoticraft.player.up_next.remove"), mouseX, mouseY);
            }
            Icon.CLOSE.drawCentered(graphics, remove.x(), remove.y(), REMOVE, REMOVE, Theme.TEXT_MUTED);
        }
        graphics.text(
                font,
                Paint.fit(font, track.title(), textWidth),
                textX,
                box.y() + 2,
                playing ? Theme.NOW_TEXT : Theme.TEXT,
                false);
        graphics.text(
                font, Paint.fit(font, track.composers(), textWidth), textX, box.y() + 12, Theme.TEXT_FAINT, false);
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
        if (!(rowAt(event.y()) instanceof TrackRow track)) {
            return;
        }
        if (track.part() == Part.QUEUED && removeBox(rowBox(track)).contains(event.x(), event.y())) {
            dispatch.accept(new LibraryIntent.RemoveQueued(track.place(), track.trackId()));
            return;
        }
        switch (track.part()) {
            case QUEUED -> {
                // Whether it plays or moves shows once the mouse lets go.
                held = track;
                pressY = event.y();
                holdY = event.y();
                dragging = false;
            }
            case LISTED -> dispatch.accept(new LibraryIntent.JumpAhead(track.place(), track.trackId()));
            case NOW_PLAYING -> {}
        }
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dx, double dy) {
        if (held != null) {
            holdY = event.y();
            dragging |= Math.abs(holdY - pressY) > DRAG_START;
        }
    }

    /** Drops a dragged track where it is, or plays a held track the mouse did not move. */
    @Override
    public void onRelease(MouseButtonEvent event) {
        TrackRow track = held;
        held = null;
        if (track == null) {
            return;
        }
        if (!dragging) {
            dispatch.accept(new LibraryIntent.JumpToQueued(track.place(), track.trackId()));
            return;
        }
        dragging = false;
        Drop drop = rows().drop(track, offsetAt(event.y()));
        if (drop != null) {
            dispatch.accept(new LibraryIntent.MoveQueued(track.place(), drop.to(), track.trackId()));
        }
    }

    /** How far from the top of the list a height on the screen is. */
    private int offsetAt(double screenY) {
        return (int) (screenY - listBox().y() + scroll);
    }

    /** The row under a height on the screen, if any. */
    private @Nullable Row rowAt(double screenY) {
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
    private UpNextRows rows() {
        LibraryState current = state.get();
        if (current != shownState) {
            rows = UpNextRows.of(current);
            shownState = current;
        }
        return rows;
    }

    /** Where a row shows on the screen. */
    private Box rowBox(Row row) {
        Box list = listBox();
        return new Box(list.x(), list.y() + row.top() - (int) scroll, list.width(), row.height());
    }

    /** Where the cross that takes a queued track out shows in its row. */
    private static Box removeBox(Box row) {
        return new Box(row.right() - REMOVE, row.y() + (row.height() - REMOVE) / 2, REMOVE, REMOVE);
    }

    private Box listBox() {
        Box inner = new Box(getX(), getY(), width, height).inset(PADDING);
        return new Box(inner.x(), inner.y() + TITLE, inner.width(), Math.max(0, inner.height() - TITLE));
    }

    private static String key(Part part) {
        return switch (part) {
            case NOW_PLAYING -> "now_playing";
            case QUEUED -> "queued";
            case LISTED -> "listed";
        };
    }
}
