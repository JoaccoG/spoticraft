package io.github.joaccog.spoticraft.common.ui;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.joaccog.spoticraft.core.collections.Playlist;
import io.github.joaccog.spoticraft.core.collections.PlaylistSort;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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
 * The player's sidebar: the brand, the library's views, Spoticraft's mixes and the player's playlists. The playlists
 * take the room left below the rest and scroll when they do not fit in it.
 */
final class Sidebar extends AbstractWidget {
    private static final int PADDING = 6;
    private static final int ROW = 13;
    private static final Line SETTINGS = Line.item("spoticraft.player.settings", Target.SETTINGS);
    private static final int SECTION_GAP = 8;
    private static final int SCROLL_STEP = ROW * 2;
    /** How many playlists the sidebar makes room for before the mixes. */
    private static final int MIN_PLAYLISTS = 3;
    /** How far the mouse moves a held playlist before it drags it rather than clicks it. */
    private static final int DRAG_START = 3;

    private final Font font;
    private final Supplier<LibraryState> state;
    private final PlayerView view;
    private final TrackDrag drag;
    private final Actions actions;
    private final List<Line> lines;
    /** The lines without the mixes, for a sidebar too short to also show the playlists. */
    private final List<Line> withoutMixes;

    private double scroll;

    /** The playlist the mouse holds and where it shows, or null. */
    private @Nullable Held held;
    /** Where the mouse took it and where the mouse is now, as heights on the screen. */
    private double pressY;

    private double holdY;
    /** Whether the mouse moved the held playlist far enough to drag it. */
    private boolean dragging;

    /**
     * @param view tells which page shows, to mark it
     * @param drag a track the player drags, to mark the playlist it would go to
     */
    Sidebar(Box box, Font font, Supplier<LibraryState> state, PlayerView view, TrackDrag drag, Actions actions) {
        super(box.x(), box.y(), box.width(), box.height(), Component.translatable("spoticraft.player.library"));
        this.font = font;
        this.state = state;
        this.view = view;
        this.drag = drag;
        this.actions = actions;
        this.lines = lines(true);
        this.withoutMixes = lines(false);
    }

    private static List<Line> lines(boolean mixes) {
        List<Line> lines = new ArrayList<>();
        lines.add(Line.item("spoticraft.player.library", Target.LIBRARY));
        lines.add(Line.item("spoticraft.player.your_music", Target.YOUR_MUSIC));
        lines.add(Line.item("spoticraft.player.liked", Target.LIKED));
        lines.add(Line.item("spoticraft.player.recent", Target.RECENT));
        lines.add(Line.item("spoticraft.player.never_play", Target.NEVER_PLAY));
        lines.add(Line.item("spoticraft.player.stats", Target.STATS));
        if (mixes) {
            lines.add(Line.header("spoticraft.player.mixes"));
            lines.add(Line.item("spoticraft.player.mix.favorites", Target.COMMUNITY_FAVORITES));
            lines.add(Line.item("spoticraft.player.mix.classics", Target.ALL_TIME_CLASSICS));
        }
        lines.add(new Line(Kind.HEADER, Component.translatable("spoticraft.player.playlists"), Target.SORT));
        lines.add(Line.item("spoticraft.player.playlists.new", Target.NEW_PLAYLIST));
        return List.copyOf(lines);
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int x = getX() + PADDING;
        int y = getY() + PADDING;
        Icon.NOTE.draw(graphics, x, y + 1, Theme.ACCENT);
        graphics.text(font, Component.translatable("spoticraft.player.title"), x + 11, y + 1, Theme.TEXT, false);
        Placed placed = placed();
        placed.lines().forEach(line -> drawLine(graphics, line.line(), line.y(), mouseX, mouseY));
        drawPlaylists(graphics, placed.playlists(), mouseX, mouseY);
        drawLine(graphics, SETTINGS, footerY(), mouseX, mouseY);
    }

    /**
     * Where the lines go, top to bottom. On a short screen the mixes make way for a few of the player's playlists, the
     * lines that still do not fit are left out instead of spilling past the panel, and the playlists get the room left.
     */
    private Placed placed() {
        Placed placed = placed(lines);
        int wanted = Math.min(state.get().playlists().size(), MIN_PLAYLISTS) * ROW;
        return placed.playlists().height() < wanted ? placed(withoutMixes) : placed;
    }

    private Placed placed(List<Line> lines) {
        int y = getY() + PADDING + ROW + SECTION_GAP;
        // The last row stays free for the settings, which always show at the foot of the panel.
        int bottom = footerY() - SECTION_GAP / 2;
        List<PlacedLine> placed = new ArrayList<>();
        for (Line line : lines) {
            int needed = line.kind() == Kind.HEADER ? ROW + SECTION_GAP / 2 : ROW;
            if (y + needed > bottom) {
                return new Placed(placed, new Box(getX(), bottom, width, 0));
            }
            placed.add(new PlacedLine(line, line.kind() == Kind.HEADER ? y + SECTION_GAP / 2 : y));
            y += needed;
        }
        return new Placed(placed, new Box(getX(), y, width, bottom - y));
    }

    private void drawLine(GuiGraphicsExtractor graphics, Line line, int y, int mouseX, int mouseY) {
        int x = getX() + PADDING;
        int textWidth = width - 2 * PADDING;
        if (line.kind() == Kind.HEADER) {
            int labelWidth = textWidth;
            if (line.target() == Target.SORT) {
                labelWidth -= font.width(sortLabel(state.get().playlistSort())) + 6;
                drawSort(graphics, y, mouseX, mouseY);
            }
            graphics.text(font, Paint.fit(font, line.label().getString(), labelWidth), x, y, Theme.TEXT_FAINT, false);
            return;
        }
        Box row = rowBox(y);
        boolean hovered = row.contains(mouseX, mouseY);
        switch (line.target()) {
            case SORT -> {}
            case LIBRARY,
                    YOUR_MUSIC,
                    LIKED,
                    RECENT,
                    NEVER_PLAY,
                    STATS,
                    COMMUNITY_FAVORITES,
                    ALL_TIME_CLASSICS,
                    SETTINGS -> {
                if (shows(line.target())) {
                    graphics.fill(row.x(), row.y(), row.right(), row.bottom(), Theme.SELECTED);
                } else if (hovered) {
                    graphics.fill(row.x(), row.y(), row.right(), row.bottom(), Theme.HOVER);
                }
                if (hovered && line.target() == Target.LIKED && drag.trackId() != null) {
                    graphics.outline(row.x(), row.y(), row.width(), row.height(), Theme.ACCENT);
                }
            }
            case NEW_PLAYLIST -> {
                if (hovered) {
                    graphics.fill(row.x(), row.y(), row.right(), row.bottom(), Theme.HOVER);
                }
            }
            case NONE -> {}
        }
        graphics.text(font, Paint.fit(font, line.label().getString(), textWidth), x, y, Theme.TEXT, false);
    }

    /** How the playlists are sorted, at the right of their header. Clicking it sorts them the next way. */
    private void drawSort(GuiGraphicsExtractor graphics, int y, int mouseX, int mouseY) {
        PlaylistSort sort = state.get().playlistSort();
        Component label = sortLabel(sort);
        Box box = sortBox(y, label);
        boolean hovered = box.contains(mouseX, mouseY);
        if (hovered) {
            graphics.setTooltipForNextFrame(
                    font, Component.translatable("spoticraft.player.playlists.sort", label), mouseX, mouseY);
        }
        graphics.text(font, label, box.x() + 1, y, hovered ? Theme.TEXT : Theme.TEXT_FAINT, false);
    }

    private static Component sortLabel(PlaylistSort sort) {
        return Component.translatable(
                "spoticraft.player.playlists.sort." + sort.name().toLowerCase(Locale.ROOT));
    }

    /** Where the sort shows in the header whose text starts at a height. */
    private Box sortBox(int y, Component label) {
        int labelWidth = font.width(label) + 2;
        return new Box(getX() + width - PADDING - labelWidth, y - 2, labelWidth, ROW);
    }

    /** The player's playlists, in the room left, scrolled as far as the player scrolled them. */
    private void drawPlaylists(GuiGraphicsExtractor graphics, Box area, int mouseX, int mouseY) {
        List<Playlist> playlists = state.get().playlists();
        if (area.height() < ROW) {
            return;
        }
        if (playlists.isEmpty()) {
            Component empty = Component.translatable("spoticraft.player.playlists.empty");
            graphics.text(
                    font,
                    Paint.fit(font, empty.getString(), width - 2 * PADDING),
                    getX() + PADDING,
                    area.y(),
                    Theme.TEXT_FAINT,
                    false);
            return;
        }
        scroll = Math.clamp(scroll, 0, Math.max(0, playlists.size() * ROW - area.height()));
        graphics.enableScissor(area.x(), area.y() - 2, area.right(), area.bottom());
        int y = area.y() - (int) scroll;
        Held dragged = dragging ? held : null;
        for (Playlist playlist : playlists) {
            if (dragged != null && playlist.id().equals(dragged.playlistId())) {
                Box row = rowBox(y);
                graphics.outline(row.x(), row.y(), row.width(), row.height(), Theme.BORDER);
            } else if (y + ROW > area.y() && y < area.bottom()) {
                Box row = rowBox(y);
                boolean open = playlist.id().equals(view.playlistId());
                boolean hovered = area.contains(mouseX, mouseY) && row.contains(mouseX, mouseY);
                if (open) {
                    graphics.fill(row.x(), row.y(), row.right(), row.bottom(), Theme.SELECTED);
                } else if (hovered) {
                    graphics.fill(row.x(), row.y(), row.right(), row.bottom(), Theme.HOVER);
                }
                if (hovered && drag.trackId() != null) {
                    graphics.outline(row.x(), row.y(), row.width(), row.height(), Theme.ACCENT);
                }
                graphics.text(
                        font,
                        Paint.fit(font, playlist.name(), width - 2 * PADDING),
                        getX() + PADDING,
                        y,
                        open ? Theme.TEXT : Theme.TEXT_MUTED,
                        false);
            }
            y += ROW;
        }
        if (dragged != null) {
            int to = Reorder.to(playlists.size(), dragged.place(), ROW, offsetIn(area, holdY));
            if (to >= 0) {
                int lineY = area.y() - 2 - (int) scroll + (to > dragged.place() ? to + 1 : to) * ROW;
                graphics.fill(area.x() + 2, lineY - 1, area.right() - 2, lineY + 1, Theme.ACCENT);
            }
        }
        graphics.disableScissor();
        if (dragged != null) {
            graphics.nextStratum();
            Box row = rowBox((int) holdY - ROW / 2 + 2);
            graphics.fill(row.x(), row.y(), row.right(), row.bottom(), Theme.MENU);
            graphics.outline(row.x(), row.y(), row.width(), row.height(), Theme.NOW_BORDER);
            graphics.text(
                    font,
                    Paint.fit(font, playlists.get(dragged.place()).name(), width - 2 * PADDING),
                    getX() + PADDING,
                    row.y() + 2,
                    Theme.TEXT,
                    false);
        }
    }

    /** How far from the top of the playlists, as scrolled, a height on the screen is. */
    private int offsetIn(Box area, double screenY) {
        return (int) (screenY - area.y() + 2 + scroll);
    }

    /** Right-clicking a playlist opens what else can be done with it. */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT && isMouseOver(event.x(), event.y())) {
            Playlist playlist = playlistAt(placed().playlists(), event.x(), event.y());
            if (playlist != null) {
                actions.playlistMenu(playlist.id(), event.x(), event.y());
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        Placed placed = placed();
        for (PlacedLine line : placed.lines()) {
            if (line.line().target() == Target.SORT) {
                PlaylistSort sort = state.get().playlistSort();
                if (sortBox(line.y(), sortLabel(sort)).contains(event.x(), event.y())) {
                    actions.sortPlaylists(sort.next());
                    return;
                }
            }
            if (line.line().kind() == Kind.ITEM && rowBox(line.y()).contains(event.x(), event.y())) {
                switch (line.line().target()) {
                    case LIBRARY -> actions.openLibrary();
                    case YOUR_MUSIC -> actions.openYourMusic();
                    case LIKED -> actions.openLiked();
                    case RECENT -> actions.openRecent();
                    case NEVER_PLAY -> actions.openNeverPlay();
                    case STATS -> actions.openStats();
                    case COMMUNITY_FAVORITES -> actions.openMix(Mix.COMMUNITY_FAVORITES);
                    case ALL_TIME_CLASSICS -> actions.openMix(Mix.ALL_TIME_CLASSICS);
                    case NEW_PLAYLIST -> actions.newPlaylist();
                    case NONE, SORT, SETTINGS -> {}
                }
                return;
            }
        }
        if (rowBox(footerY()).contains(event.x(), event.y())) {
            actions.openSettings();
            return;
        }
        Playlist playlist = playlistAt(placed.playlists(), event.x(), event.y());
        if (playlist != null) {
            // Whether it opens or moves shows once the mouse lets go.
            held = new Held(playlist.id(), state.get().playlists().indexOf(playlist));
            pressY = event.y();
            holdY = event.y();
            dragging = false;
        }
    }

    /** Only playlists sorted by hand can be dragged. */
    @Override
    protected void onDrag(MouseButtonEvent event, double dx, double dy) {
        if (held != null && state.get().playlistSort() == PlaylistSort.CUSTOM) {
            holdY = event.y();
            dragging |= Math.abs(holdY - pressY) > DRAG_START;
        }
    }

    /** Drops a dragged playlist where it is, or opens a held playlist the mouse did not move. */
    @Override
    public void onRelease(MouseButtonEvent event) {
        Held playlist = held;
        held = null;
        if (playlist == null) {
            return;
        }
        if (!dragging) {
            actions.openPlaylist(playlist.playlistId());
            return;
        }
        dragging = false;
        int to = Reorder.to(
                state.get().playlists().size(), playlist.place(), ROW, offsetIn(placed().playlists(), event.y()));
        if (to >= 0) {
            actions.movePlaylist(playlist.place(), to, playlist.playlistId());
        }
    }

    /** Whether the main panel shows the page a line leads to. */
    private boolean shows(Target target) {
        TrackCollection open = view.collection();
        return switch (target) {
            case LIBRARY -> view.library();
            case YOUR_MUSIC -> open instanceof TrackCollection.YourMusic;
            case STATS -> view.stats();
            case SETTINGS -> view.settings();
            case LIKED -> open instanceof TrackCollection.Liked;
            case RECENT -> open instanceof TrackCollection.Recent;
            case NEVER_PLAY -> open instanceof TrackCollection.NeverPlayed;
            case COMMUNITY_FAVORITES -> new TrackCollection.OfMix(Mix.COMMUNITY_FAVORITES).equals(open);
            case ALL_TIME_CLASSICS -> new TrackCollection.OfMix(Mix.ALL_TIME_CLASSICS).equals(open);
            case NEW_PLAYLIST, SORT, NONE -> false;
        };
    }

    /** Whether a point of the screen is on the liked tracks' line, to drop a track there and like it. */
    boolean onLiked(double x, double y) {
        return placed().lines().stream()
                .anyMatch(line ->
                        line.line().target() == Target.LIKED && rowBox(line.y()).contains(x, y));
    }

    /** The ID of the playlist under a point of the screen, if any. */
    @Nullable
    String playlistIdAt(double x, double y) {
        Playlist playlist = playlistAt(placed().playlists(), x, y);
        return playlist == null ? null : playlist.id();
    }

    /** The playlist under a point of the screen, if any. */
    private @Nullable Playlist playlistAt(Box area, double x, double y) {
        if (!area.contains(x, y)) {
            return null;
        }
        List<Playlist> playlists = state.get().playlists();
        int place = (int) Math.floor((y - area.y() + scroll + 2) / ROW);
        return place >= 0 && place < playlists.size() ? playlists.get(place) : null;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!isMouseOver(mouseX, mouseY)) {
            return false;
        }
        scroll -= scrollY * SCROLL_STEP;
        return true;
    }

    /** Where the settings show: the last row of the panel. */
    private int footerY() {
        return getY() + height - PADDING - ROW;
    }

    /** Where a row whose text starts at a height shows its highlight. */
    private Box rowBox(int y) {
        return new Box(getX() + 2, y - 2, width - 4, ROW);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
    }

    private enum Kind {
        HEADER,
        ITEM
    }

    /** What the sidebar's lines lead to. */
    interface Actions {
        void openLibrary();

        void openYourMusic();

        void openLiked();

        void openRecent();

        void openNeverPlay();

        void openStats();

        void openSettings();

        void openMix(Mix mix);

        void openPlaylist(String playlistId);

        /** Asks the player for a new playlist. */
        void newPlaylist();

        /** Opens the menu of a playlist where the player right-clicked it. */
        void playlistMenu(String playlistId, double mouseX, double mouseY);

        void sortPlaylists(PlaylistSort sort);

        /** Moves a playlist sorted by hand to another place, as {@link LibraryIntent.MovePlaylist} takes it. */
        void movePlaylist(int from, int to, String playlistId);
    }

    /**
     * A playlist the mouse holds.
     *
     * @param place where it shows among the playlists, from 0
     */
    private record Held(String playlistId, int place) {}

    /** What a line leads to. */
    private enum Target {
        LIBRARY,
        YOUR_MUSIC,
        LIKED,
        RECENT,
        NEVER_PLAY,
        STATS,
        COMMUNITY_FAVORITES,
        ALL_TIME_CLASSICS,
        /** The settings, at the foot of the panel. */
        SETTINGS,
        NEW_PLAYLIST,
        /** How the playlists are sorted. */
        SORT,
        /** Nothing, as for a header. */
        NONE
    }

    private record Line(Kind kind, Component label, Target target) {
        static Line header(String key) {
            return new Line(Kind.HEADER, Component.translatable(key), Target.NONE);
        }

        static Line item(String key, Target target) {
            return new Line(Kind.ITEM, Component.translatable(key), target);
        }
    }

    /** A line and the height its text starts at. */
    private record PlacedLine(Line line, int y) {}

    /** Where the lines go, and the room left for the playlists. */
    private record Placed(List<PlacedLine> lines, Box playlists) {}
}
