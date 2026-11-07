package io.github.joaccog.spoticraft.common.ui;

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
import org.jspecify.annotations.Nullable;

/**
 * Up next, in a panel beside the track list: the track playing, the tracks queued and the list's tracks still to come,
 * in a list that scrolls. Clicking a track plays it now, skipping the ones before it, and a queued track's cross
 * takes it out of the queue.
 */
final class UpNextPanel extends AbstractWidget {
    private static final int PADDING = 6;
    private static final int TITLE = 18;
    private static final int COVER = 14;
    private static final int SCROLL_STEP = UpNextRows.TRACK_HEIGHT * 2;
    private static final int REMOVE = 12;

    private final Font font;
    private final Supplier<LibraryState> state;
    private final Consumer<LibraryIntent> dispatch;
    private double scroll;

    private @Nullable LibraryState shownState;
    private UpNextRows rows = new UpNextRows(List.of());

    UpNextPanel(Box box, Font font, Supplier<LibraryState> state, Consumer<LibraryIntent> dispatch) {
        super(box.x(), box.y(), box.width(), box.height(), Component.translatable("spoticraft.player.up_next"));
        this.font = font;
        this.state = state;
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
            boolean hovered = list.contains(mouseX, mouseY) && box.contains(mouseX, mouseY);
            switch (row) {
                case HeadingRow heading -> drawHeading(graphics, heading, box);
                case TrackRow track -> drawTrack(graphics, track, box, hovered, mouseX, mouseY);
            }
        }
        graphics.disableScissor();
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
        graphics.fill(box.x(), coverY, box.x() + COVER, coverY + COVER, Theme.withAlpha(Theme.ACCENT, 0x40));
        graphics.outline(box.x(), coverY, COVER, COVER, Theme.BORDER);
        Icon.NOTE.drawCentered(graphics, box.x(), coverY, COVER, COVER, Theme.ACCENT);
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
            case QUEUED -> dispatch.accept(new LibraryIntent.JumpToQueued(track.place(), track.trackId()));
            case LISTED -> dispatch.accept(new LibraryIntent.JumpAhead(track.place(), track.trackId()));
            case NOW_PLAYING -> {}
        }
    }

    /** The row under a height on the screen, if any. */
    private @Nullable Row rowAt(double screenY) {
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
