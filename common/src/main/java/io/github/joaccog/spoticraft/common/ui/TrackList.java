package io.github.joaccog.spoticraft.common.ui;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.joaccog.spoticraft.common.ui.TrackRows.AlbumRow;
import io.github.joaccog.spoticraft.common.ui.TrackRows.Row;
import io.github.joaccog.spoticraft.common.ui.TrackRows.TrackRow;
import io.github.joaccog.spoticraft.core.catalog.Album;
import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.catalog.Track;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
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
 * The library's tracks, grouped by album, in a scrolling list that draws only the rows in view (ADR-0005). Clicking a
 * track plays it and goes on through the tracks listed, the search's results while searching, folded albums included.
 * Right-clicking a track opens what else can be done with it, and dragging it takes it to a playlist. Clicking an album's header folds its tracks away or
 * brings them back.
 */
final class TrackList extends AbstractWidget {
    private static final int SCROLLBAR = 3;
    private static final int SCROLL_STEP = TrackRows.TRACK_HEIGHT * 3;
    private static final int COVER = 16;
    /** How far the mouse moves a held track before it drags it rather than clicks it. */
    private static final int DRAG_START = 3;

    private final Font font;
    private final Supplier<LibraryState> state;
    private final CoverArt covers;
    private final Supplier<String> query;
    private final Consumer<LibraryIntent> dispatch;
    private final TrackMenuOpener menu;
    private final TrackDrag drag;
    private final TrackDropper dropper;
    /** Opens the page of an album whose name the player clicks. */
    private final Consumer<TrackCollection> open;

    private final Set<String> collapsed = new HashSet<>();
    /** Which tracks of the library it lists. */
    private Predicate<Track> scope = track -> true;
    /** Whether it lists every track by title rather than grouped by album. */
    private boolean flat;

    /** The track the mouse holds, or null. */
    private @Nullable TrackRow held;

    private double pressX;
    private double pressY;
    private double scroll;

    private @Nullable LibraryState shownState;
    private String shownQuery = "";
    private TrackRows rows = new TrackRows(List.of());
    /** The IDs of the tracks listed, in the order they show. */
    private List<String> listed = List.of();

    private boolean stale = true;

    /**
     * @param dispatch carries out what the player asks of a track, such as playing it
     * @param menu opens the menu of a track the player right-clicks
     */
    TrackList(
            Box box,
            Font font,
            Supplier<LibraryState> state,
            CoverArt covers,
            Supplier<String> query,
            Consumer<LibraryIntent> dispatch,
            TrackMenuOpener menu,
            TrackDrag drag,
            TrackDropper dropper,
            Consumer<TrackCollection> open) {
        super(box.x(), box.y(), box.width(), box.height(), Component.translatable("spoticraft.player.library"));
        this.font = font;
        this.state = state;
        this.covers = covers;
        this.query = query;
        this.dispatch = dispatch;
        this.menu = menu;
        this.drag = drag;
        this.dropper = dropper;
        this.open = open;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        TrackRows current = rows();
        Box list = listBox();
        scroll = Math.clamp(scroll, 0, Math.max(0, current.height() - list.height()));
        TrackColumns columns = TrackColumns.of(list);
        LibraryState shown = state.get();
        columns.drawHeader(graphics, font, new Box(getX(), getY(), width, height));
        graphics.enableScissor(list.x(), list.y(), list.right(), list.bottom());
        int offset = (int) scroll;
        for (Row row : current.between(offset, offset + list.height())) {
            int y = list.y() + row.top() - offset;
            Box box = new Box(list.x(), y, list.width() - SCROLLBAR - 2, row.height());
            boolean hovered = list.contains(mouseX, mouseY) && box.contains(mouseX, mouseY);
            switch (row) {
                case AlbumRow album -> drawAlbum(graphics, album, box, hovered, mouseX, mouseY);
                case TrackRow track ->
                    columns.drawTrack(
                            graphics,
                            font,
                            box,
                            new TrackColumns.Cells(
                                    String.valueOf(track.number()),
                                    track.title(),
                                    track.composers(),
                                    track.moods(),
                                    track.playing(),
                                    true,
                                    shown.likes(track.trackId()),
                                    shown.blocks(track.trackId()),
                                    null),
                            hovered,
                            0);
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

    /** The cover of the album with a key: the cover of its first track that has one. */
    private @Nullable Identifier albumCover(String key) {
        for (AlbumGroup group : state.get().albums()) {
            Album album = group.album();
            if (album != null && album.id().equals(key)) {
                return covers.ofAlbum(group.tracks());
            }
        }
        return null;
    }

    private void drawAlbum(
            GuiGraphicsExtractor graphics, AlbumRow album, Box box, boolean hovered, int mouseX, int mouseY) {
        if (hovered) {
            graphics.fill(box.x(), box.y() + 2, box.right(), box.bottom() - 2, Theme.HOVER);
        }
        Icon chevron = album.open() ? Icon.CHEVRON_DOWN : Icon.CHEVRON_RIGHT;
        chevron.drawCentered(graphics, box.x() + 2, box.y(), 8, box.height(), Theme.TEXT_MUTED);
        int coverX = box.x() + 13;
        int coverY = box.y() + (box.height() - COVER) / 2;
        Identifier cover = albumCover(album.key());
        if (cover != null) {
            CoverArt.draw(graphics, cover, coverX, coverY, COVER);
        } else {
            graphics.fill(coverX, coverY, coverX + COVER, coverY + COVER, Theme.withAlpha(Theme.ACCENT, 0x40));
            Icon.NOTE.drawCentered(graphics, coverX, coverY, COVER, COVER, Theme.ACCENT);
        }
        graphics.outline(coverX, coverY, COVER, COVER, Theme.BORDER);
        int textX = coverX + COVER + 6;
        Component title = album.title() == null
                ? Component.translatable("spoticraft.player.no_album")
                : Component.literal(album.title());
        int titleY = box.y() + (box.height() - font.lineHeight) / 2;
        graphics.text(font, title, textX, titleY, Theme.TEXT, false);
        Box link = titleBox(album, box);
        if (link != null && hovered && link.contains(mouseX, mouseY)) {
            graphics.fill(link.x(), titleY + font.lineHeight - 1, link.right(), titleY + font.lineHeight, Theme.TEXT);
        }
        String meta = (album.year() == null ? "" : album.year() + " · ")
                + (album.composers().isEmpty() ? "" : album.composers() + " · ")
                + Component.translatable(
                                album.trackCount() == 1 ? "spoticraft.player.track" : "spoticraft.player.tracks",
                                album.trackCount())
                        .getString();
        int metaX = textX + font.width(title) + 8;
        graphics.text(font, Paint.fit(font, meta, box.right() - metaX), metaX, titleY, Theme.TEXT_FAINT, false);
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
                Box link = titleBox(album, rowBox(album));
                if (link != null && link.contains(event.x(), event.y())) {
                    open.accept(new TrackCollection.OfAlbum(album.key()));
                    return;
                }
                if (!collapsed.remove(album.key())) {
                    collapsed.add(album.key());
                }
                stale = true;
            }
            case TrackRow track -> {
                if (TrackColumns.heartBox(rowBox(track), 0).contains(event.x(), event.y())) {
                    dispatch.accept(LibraryIntent.toggleLike(state.get(), track.trackId()));
                    return;
                }
                // Whether it plays or goes to a playlist shows once the mouse lets go.
                held = track;
                pressX = event.x();
                pressY = event.y();
            }
            case null -> {}
        }
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dx, double dy) {
        TrackRow track = held;
        if (track != null
                && drag.trackId() == null
                && Math.abs(event.x() - pressX) + Math.abs(event.y() - pressY) > DRAG_START) {
            drag.start(track.trackId(), track.title());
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
        if (drag.trackId() != null) {
            drag.end();
            dropper.drop(track.trackId(), event.x(), event.y());
        } else if (!track.playing() && !state.get().blocks(track.trackId())) {
            rows();
            dispatch.accept(new LibraryIntent.PlayTrack(track.trackId(), listed));
        }
    }

    /**
     * Where the name of an album shows in its row, which opens the album's page, or null for the tracks without an
     * album.
     */
    private @Nullable Box titleBox(AlbumRow album, Box box) {
        String title = album.title();
        if (title == null) {
            return null;
        }
        int textX = box.x() + 13 + COVER + 6;
        int titleY = box.y() + (box.height() - font.lineHeight) / 2;
        return new Box(textX, titleY - 1, font.width(title), font.lineHeight + 1);
    }

    /** Where a row shows on the screen. */
    private Box rowBox(Row row) {
        Box list = listBox();
        return new Box(list.x(), list.y() + row.top() - (int) scroll, list.width() - SCROLLBAR - 2, row.height());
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
            LibraryState matching = current.withAlbums(SearchFilter.apply(scoped(current.albums()), typed));
            if (flat) {
                rows = TrackRows.flat(matching);
                listed = TrackRows.byTitle(matching).stream().map(Track::id).toList();
            } else {
                rows = TrackRows.of(matching, searching ? Set.of() : Set.copyOf(collapsed));
                listed = matching.albums().stream()
                        .map(AlbumGroup::tracks)
                        .flatMap(List::stream)
                        .map(Track::id)
                        .toList();
            }
            if (!typed.equals(shownQuery)) {
                scroll = 0;
            }
            shownState = current;
            shownQuery = typed;
            stale = false;
        }
        return rows;
    }

    /** Lists every track by title, or groups them by album again. */
    TrackList flat(boolean flat) {
        if (this.flat != flat) {
            this.flat = flat;
            stale = true;
            scroll = 0;
        }
        return this;
    }

    /** Lists only the tracks a test lets in, such as a composer's, and lists the whole library again for none. */
    TrackList scoped(Predicate<Track> scope) {
        this.scope = scope;
        stale = true;
        return this;
    }

    private List<AlbumGroup> scoped(List<AlbumGroup> albums) {
        List<AlbumGroup> kept = new ArrayList<>();
        for (AlbumGroup group : albums) {
            List<Track> tracks = group.tracks().stream().filter(scope).toList();
            if (!tracks.isEmpty()) {
                kept.add(tracks.size() == group.tracks().size() ? group : new AlbumGroup(group.album(), tracks));
            }
        }
        return kept;
    }

    private Box listBox() {
        return new Box(getX(), getY() + TrackColumns.HEADER, width, Math.max(0, height - TrackColumns.HEADER));
    }
}
