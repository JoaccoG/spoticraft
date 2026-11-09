package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.collections.Playlist;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * Spoticraft's full-screen player. It draws the current {@link LibraryState} every frame and sends what the player does
 * to the {@link LibraryStore} as intents (ADR-0005). Closing it returns to the screen it was opened from.
 */
public final class PlayerScreen extends Screen {
    private static final int PADDING = 6;
    private static final int SEARCH_HEIGHT = 16;
    private static final int SEARCH_MAX_WIDTH = 220;
    private static final int HEADING_HEIGHT = 20;
    private static final float HEADING_SCALE = 1.5f;
    private static final List<String> FILTERS = List.of("all", "tracks", "albums", "composers", "playlists");

    private final LibraryStore store;
    private final PlayerView view;
    private final @Nullable Screen parent;
    private PlayerLayout layout = PlayerLayout.of(0, 0);
    private Box search = new Box(0, 0, 0, 0);
    private Box heading = new Box(0, 0, 0, 0);
    private String query = "";
    private @Nullable PlaybackBar bar;
    private @Nullable PopupMenu menu;
    private @Nullable Dialog dialog;
    /** Kept across rebuilds, so the list keeps its scroll and folded albums. */
    private @Nullable TrackList tracks;

    PlayerScreen(LibraryStore store, PlayerView view, @Nullable Screen parent) {
        super(Component.translatable("spoticraft.player.title"));
        this.store = store;
        this.view = view;
        this.parent = parent;
    }

    @Override
    protected void init() {
        layout = PlayerLayout.of(width, height, view.upNextOpen());
        Box content = layout.main().inset(PADDING);
        search = new Box(
                content.x(), content.y(), Math.min(SEARCH_MAX_WIDTH, content.width() * 45 / 100), SEARCH_HEIGHT);
        heading = new Box(content.x(), search.bottom() + 6, content.width(), HEADING_HEIGHT);
        Box list = new Box(
                content.x(),
                heading.bottom() + 2,
                content.width(),
                Math.max(0, content.bottom() - heading.bottom() - 2));
        addRenderableWidget(new Sidebar(layout.sidebar(), font, store::state, this::newPlaylist));
        addRenderableWidget(searchField());
        PlaybackBar playback = new PlaybackBar(
                layout.bar(), font, store::state, store::dispatch, view::upNextOpen, this::toggleUpNext);
        playback.widgets().forEach(this::addRenderableWidget);
        bar = playback;
        TrackList shown = tracks;
        if (shown == null) {
            shown = new TrackList(
                    list,
                    font,
                    store::state,
                    () -> query,
                    (trackId, listed) -> store.dispatch(new LibraryIntent.PlayTrack(trackId, listed)),
                    this::openTrackMenu);
            tracks = shown;
        } else {
            shown.setRectangle(list.width(), list.height(), list.x(), list.y());
        }
        addRenderableWidget(shown);
        if (view.upNextOpen()) {
            addRenderableWidget(new UpNextPanel(layout.upNext(), font, store::state, store::dispatch));
        }
    }

    private void toggleUpNext() {
        view.setUpNextOpen(!view.upNextOpen());
        rebuildWidgets();
    }

    private void openTrackMenu(String trackId, double mouseX, double mouseY) {
        openMenu(
                List.of(
                        entry("play_next", new LibraryIntent.PlayNext(trackId)),
                        entry("add_to_queue", new LibraryIntent.AddToQueue(trackId))),
                mouseX,
                mouseY);
    }

    private PopupMenu.Entry entry(String key, LibraryIntent intent) {
        return new PopupMenu.Entry(
                Component.translatable("spoticraft.player.menu." + key), () -> store.dispatch(intent));
    }

    private void openMenu(List<PopupMenu.Entry> entries, double mouseX, double mouseY) {
        menu = new PopupMenu(font, entries, (int) mouseX, (int) mouseY, new Box(0, 0, width, height));
    }

    /** Asks for the name of a new playlist and makes it. */
    private void newPlaylist() {
        ask(Dialog.name(
                font,
                new Box(0, 0, width, height),
                Component.translatable("spoticraft.player.playlist.create.title"),
                Component.translatable("spoticraft.player.playlist.create"),
                "",
                PlaylistNames.suggested(
                        store.state().playlists(),
                        number -> Component.translatable("spoticraft.player.playlist.default_name", number)
                                .getString()),
                Playlist.NAME_LIMIT,
                name -> store.dispatch(new LibraryIntent.CreatePlaylist(name, List.of(), created -> {}))));
    }

    /** Shows a dialog, which takes every click and key until the player answers it. */
    private void ask(Dialog asked) {
        menu = null;
        dialog = asked;
    }

    /** The open dialog, unless the player answered it. */
    private @Nullable Dialog dialog() {
        Dialog open = dialog;
        if (open != null && open.closed()) {
            dialog = null;
            return null;
        }
        return open;
    }

    /**
     * A click while a dialog is open goes to the dialog. While a menu is open, it goes to the menu and closes it,
     * wherever it lands.
     */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        Dialog asking = dialog();
        if (asking != null) {
            asking.mouseClicked(event, doubleClick);
            return true;
        }
        PopupMenu open = menu;
        if (open == null) {
            return super.mouseClicked(event, doubleClick);
        }
        menu = null;
        open.click(event.x(), event.y());
        return true;
    }

    /** A dialog takes every key. Escape closes a menu first, and the player only once no menu is open. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        Dialog asking = dialog();
        if (asking != null) {
            asking.keyPressed(event);
            return true;
        }
        if (event.isEscape() && menu != null) {
            menu = null;
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        Dialog asking = dialog();
        if (asking != null) {
            asking.charTyped(event);
            return true;
        }
        return super.charTyped(event);
    }

    private EditBox searchField() {
        EditBox field = new EditBox(
                font,
                search.x() + 16,
                search.y() + (SEARCH_HEIGHT - font.lineHeight) / 2 + 1,
                search.width() - 20,
                font.lineHeight,
                Component.translatable("spoticraft.player.search"));
        field.setBordered(false);
        field.setMaxLength(64);
        // The game draws the hint past the field's edge, so it is cut to fit.
        String hint = Component.translatable("spoticraft.player.search.hint").getString();
        field.setHint(Component.literal(Paint.fit(font, hint, field.getWidth())));
        field.setValue(query);
        field.setResponder(value -> query = value);
        return field;
    }

    /** The blurred game, dimmed, with the player's panels over it. Widgets draw on top. */
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(0, 0, width, height, Theme.BACKDROP);
        panel(graphics, layout.sidebar(), Theme.PANEL);
        panel(graphics, layout.main(), Theme.PANEL);
        if (view.upNextOpen()) {
            panel(graphics, layout.upNext(), Theme.PANEL);
        }
        panel(graphics, layout.bar(), Theme.BAR);
        panel(graphics, search, Theme.FIELD);
        Icon.SEARCH.drawCentered(graphics, search.x() + 2, search.y(), 12, search.height(), Theme.TEXT_MUTED);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        PlaybackBar playback = bar;
        if (playback != null) {
            playback.update();
        }
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        if (playback != null) {
            playback.draw(graphics);
        }
        drawFilters(graphics, mouseX, mouseY);
        drawHeading(graphics);
        PopupMenu open = menu;
        if (open != null) {
            open.draw(graphics, mouseX, mouseY);
        }
        Dialog asking = dialog();
        if (asking != null) {
            asking.draw(graphics, new Box(0, 0, width, height), mouseX, mouseY, partialTick);
        }
    }

    /** The kinds of result the search will narrow to. Only "All" works until the library search lands. */
    private void drawFilters(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int x = search.right() + 8;
        int right = layout.main().right() - PADDING;
        for (String filter : FILTERS) {
            Component label = Component.translatable("spoticraft.player.filter." + filter);
            Box chip = new Box(x, search.y() + 1, font.width(label) + 10, SEARCH_HEIGHT - 2);
            if (chip.right() > right) {
                return;
            }
            boolean on = filter.equals("all");
            if (on) {
                graphics.fill(chip.x(), chip.y(), chip.right(), chip.bottom(), Theme.LIGHT);
            } else {
                graphics.outline(chip.x(), chip.y(), chip.width(), chip.height(), Theme.BORDER);
                if (chip.contains(mouseX, mouseY)) {
                    graphics.setTooltipForNextFrame(
                            font, Component.translatable("spoticraft.player.soon", label), mouseX, mouseY);
                }
            }
            int textY = chip.y() + (chip.height() - font.lineHeight) / 2 + 1;
            graphics.text(font, label, chip.x() + 5, textY, on ? Theme.ON_LIGHT : Theme.TEXT_MUTED, false);
            x = chip.right() + 4;
        }
    }

    private void drawHeading(GuiGraphicsExtractor graphics) {
        Component title = Component.translatable("spoticraft.player.library");
        graphics.pose().pushMatrix();
        graphics.pose().translate(heading.x(), heading.y() + 2);
        graphics.pose().scale(HEADING_SCALE, HEADING_SCALE);
        graphics.text(font, title, 0, 0, Theme.TEXT, false);
        graphics.pose().popMatrix();
        List<AlbumGroup> albums = store.state().albums();
        int tracks = albums.stream().mapToInt(group -> group.tracks().size()).sum();
        long releases = albums.stream().filter(group -> group.album() != null).count();
        Component counts = Component.translatable("spoticraft.player.counts", tracks, releases);
        int x = heading.x() + (int) (font.width(title) * HEADING_SCALE) + 8;
        graphics.text(font, counts, x, heading.y() + 6, Theme.TEXT_FAINT, false);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    private static void panel(GuiGraphicsExtractor graphics, Box box, int fill) {
        Paint.panel(graphics, box.x(), box.y(), box.width(), box.height(), fill);
    }
}
