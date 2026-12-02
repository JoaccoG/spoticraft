package io.github.joaccog.spoticraft.common.ui;

import com.mojang.blaze3d.Blaze3D;
import com.mojang.blaze3d.platform.InputConstants;
import io.github.joaccog.spoticraft.common.Preferences;
import io.github.joaccog.spoticraft.common.Settings;
import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.catalog.Composer;
import io.github.joaccog.spoticraft.core.catalog.Track;
import io.github.joaccog.spoticraft.core.collections.Playlist;
import io.github.joaccog.spoticraft.core.collections.PlaylistSort;
import io.github.joaccog.spoticraft.infra.sources.ImportedMusic;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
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
    /** The narrowest the search field gets so that every chip fits beside it. */
    private static final int SEARCH_MIN_WIDTH = 80;

    private static final int HEADING_HEIGHT = 20;
    private static final float HEADING_SCALE = 1.5f;
    /** The size of the buttons beside a playlist's title. */
    private static final int ACTION = 16;

    private final LibraryStore store;
    private final CoverArt covers;
    private final Preferences preferences;
    private final PlayerView view;
    private final @Nullable Screen parent;
    private PlayerLayout layout = PlayerLayout.of(0, 0);
    private Box search = new Box(0, 0, 0, 0);
    private Box heading = new Box(0, 0, 0, 0);
    /** Whether the chips show on a row of their own below the search field, for want of room beside it. */
    private boolean chipsBelow;

    private String query = "";
    private @Nullable PlaybackBar bar;
    private @Nullable PopupMenu menu;
    private @Nullable Dialog dialog;
    /** Kept across rebuilds, so the list keeps its scroll and folded albums. */
    private @Nullable TrackList tracks;
    /** The open collection's tracks, kept across rebuilds while it stays open, so the list keeps its scroll. */
    private @Nullable CollectionTracks collectionTracks;
    /** The open composer's tracks, kept across rebuilds while the composer stays open. */
    private @Nullable TrackList composerTracks;

    private TrackCollection.@Nullable OfComposer shownComposer;
    /** Whether the search field takes the keys once the screen is built again. */
    private boolean searching;

    private final TrackDrag drag = new TrackDrag();
    private @Nullable Sidebar sidebar;

    PlayerScreen(
            LibraryStore store, CoverArt covers, Preferences preferences, PlayerView view, @Nullable Screen parent) {
        super(Component.translatable("spoticraft.player.title"));
        this.store = store;
        this.covers = covers;
        this.preferences = preferences;
        this.view = view;
        this.parent = parent;
    }

    @Override
    protected void init() {
        layout = PlayerLayout.of(width, height, view.upNextOpen());
        Box content = layout.main().inset(PADDING);
        int beside = content.width() - chipsWidth();
        int widest = Math.min(SEARCH_MAX_WIDTH, content.width() * 45 / 100);
        // The chips go beside the search field while it keeps a useful width, and on a row of their own below it.
        chipsBelow = beside < Math.min(SEARCH_MIN_WIDTH, widest);
        search = new Box(content.x(), content.y(), chipsBelow ? widest : Math.min(widest, beside), SEARCH_HEIGHT);
        int top = search.bottom();
        for (Chip chip : chips()) {
            top = Math.max(top, chip.box().bottom());
        }
        heading = new Box(content.x(), top + 6, content.width(), HEADING_HEIGHT);
        Box list = new Box(
                content.x(),
                heading.bottom() + 2,
                content.width(),
                Math.max(0, content.bottom() - heading.bottom() - 2));
        Sidebar side = new Sidebar(layout.sidebar(), font, store::state, view, drag, new SidebarActions());
        sidebar = side;
        addRenderableWidget(side);
        EditBox field = searchField();
        addRenderableWidget(field);
        if (searching) {
            searching = false;
            setFocused(field);
        }
        PlaybackBar playback = new PlaybackBar(
                layout.bar(), font, store::state, covers, store::dispatch, view::upNextOpen, this::toggleUpNext);
        playback.widgets().forEach(this::addRenderableWidget);
        bar = playback;
        TrackCollection collection = view.collection();
        if (collection != null && !collection.exists(store.state())) {
            view.open(null);
            collection = null;
        }
        if (collection instanceof TrackCollection.OfComposer composer) {
            addRenderableWidget(composerList(list, composer));
            addPlayButton(composer);
        } else if (collection != null) {
            CollectionTracks open = collectionTracks;
            if (open == null || !open.collection().equals(collection)) {
                open = new CollectionTracks(
                        list,
                        font,
                        store::state,
                        collection,
                        store::dispatch,
                        this::openTrackMenu,
                        drag,
                        this::dropTrack);
                collectionTracks = open;
            } else {
                open.setRectangle(list.width(), list.height(), list.x(), list.y());
            }
            addRenderableWidget(open);
            switch (collection) {
                case TrackCollection.OfPlaylist playlist -> addPlaylistActions(playlist.playlistId());
                case TrackCollection.Liked liked -> addPlayButton(liked);
                case TrackCollection.NeverPlayed neverPlayed -> {}
                case TrackCollection.Recent recent -> {}
                case TrackCollection.OfMix mix -> addPlayButton(mix);
                case TrackCollection.YourMusic yourMusic -> addImportActions(yourMusic);
                case TrackCollection.OfAlbum album -> addPlayButton(album);
                case TrackCollection.OfComposer composer -> {}
            }
        } else if (view.stats()) {
            addRenderableWidget(new StatsPanel(list, font, store::state, store::dispatch));
        } else if (view.settings()) {
            addRenderableWidget(new SettingsPanel(list, font, this::settingRows));
        } else {
            switch (view.filter()) {
                case ALL -> addRenderableWidget(trackList(list).flat(false));
                case TRACKS -> addRenderableWidget(trackList(list).flat(true));
                case ALBUMS ->
                    addRenderableWidget(entryList(
                            list,
                            () -> LibraryEntries.albums(store.state(), query),
                            Component.translatable("spoticraft.player.albums.empty")));
                case COMPOSERS ->
                    addRenderableWidget(entryList(
                            list,
                            () -> LibraryEntries.composers(store.state(), query),
                            Component.translatable("spoticraft.player.composers.empty")));
                case PLAYLISTS ->
                    addRenderableWidget(entryList(
                            list,
                            () -> LibraryEntries.playlists(store.state(), query),
                            Component.translatable("spoticraft.player.playlists.none")));
            }
        }
        if (view.upNextOpen()) {
            addRenderableWidget(new UpNextPanel(layout.upNext(), font, store::state, covers, store::dispatch));
        }
    }

    /** The buttons at the right of a playlist's title. */
    private void addPlaylistActions(String playlistId) {
        IconButton play = addPlayButton(new TrackCollection.OfPlaylist(playlistId));
        int y = play.getY();
        IconButton rename = IconButton.plain(
                ACTION,
                Icon.PENCIL,
                Component.translatable("spoticraft.player.playlist.rename"),
                () -> renamePlaylist(playlistId));
        rename.setPosition(play.getX() - 4 - ACTION, y);
        addRenderableWidget(rename);
        IconButton delete = IconButton.plain(
                ACTION,
                Icon.TRASH,
                Component.translatable("spoticraft.player.playlist.delete"),
                () -> deletePlaylist(playlistId));
        delete.setPosition(rename.getX() - 2 - ACTION, y);
        addRenderableWidget(delete);
    }

    /** The buttons at the right of the title of the player's own music. */
    private void addImportActions(TrackCollection.YourMusic yourMusic) {
        IconButton play = addPlayButton(yourMusic);
        int y = play.getY();
        IconButton folder = IconButton.plain(
                ACTION,
                Icon.FOLDER,
                Component.translatable("spoticraft.player.your_music.add_folder"),
                () -> MusicPicker.pickFolders(this::importMusic));
        folder.setPosition(play.getX() - 4 - ACTION, y);
        addRenderableWidget(folder);
        IconButton files = IconButton.plain(
                ACTION,
                Icon.PLUS,
                Component.translatable("spoticraft.player.your_music.add_files"),
                () -> MusicPicker.pickFiles(
                        Component.translatable("spoticraft.player.your_music.music_files")
                                .getString(),
                        this::importMusic));
        files.setPosition(folder.getX() - 2 - ACTION, y);
        addRenderableWidget(files);
    }

    /** Copies the files and folders dropped on the window into the library and shows the player's own music. */
    @Override
    public void onFilesDrop(List<Path> files) {
        importMusic(files);
        open(new TrackCollection.YourMusic());
    }

    /** Copies the music at these paths into the library. */
    private void importMusic(List<Path> paths) {
        store.dispatch(new LibraryIntent.ImportMusic(paths));
    }

    /** The button at the right of a collection's title that plays it from the start, or from anywhere shuffling. */
    private IconButton addPlayButton(TrackCollection collection) {
        IconButton play = IconButton.primary(
                ACTION,
                Icon.PLAY,
                Component.translatable("spoticraft.player.collection.play"),
                () -> store.dispatch(
                        new LibraryIntent.PlayAll(CollectionRows.of(collection.tracks(store.state()), store.state())
                                .playable())));
        play.setPosition(heading.right() - ACTION, heading.y() + (heading.height() - ACTION) / 2);
        addRenderableWidget(play);
        return play;
    }

    /** What can be done with a playlist the player right-clicked in the sidebar. */
    private void openPlaylistMenu(String playlistId, double mouseX, double mouseY) {
        openMenu(
                List.of(
                        new PopupMenu.Entry(
                                Component.translatable("spoticraft.player.playlist.rename"),
                                () -> renamePlaylist(playlistId)),
                        new PopupMenu.Entry(
                                Component.translatable("spoticraft.player.playlist.delete"),
                                () -> deletePlaylist(playlistId))),
                mouseX,
                mouseY);
    }

    /** Asks whether to delete a playlist for good, and deletes it. The library shows again if it was open. */
    private void deletePlaylist(String playlistId) {
        store.state()
                .playlist(playlistId)
                .ifPresent(playlist -> ask(Dialog.confirm(
                        font,
                        new Box(0, 0, width, height),
                        Component.translatable("spoticraft.player.playlist.delete.title"),
                        Component.translatable("spoticraft.player.playlist.delete.message", playlist.name()),
                        Component.translatable("spoticraft.player.playlist.delete"),
                        Component.translatable("spoticraft.player.dialog.cancel"),
                        () -> {
                            store.dispatch(new LibraryIntent.DeletePlaylist(playlistId));
                            if (playlistId.equals(view.playlistId())) {
                                open(null);
                            }
                        })));
    }

    /** Asks for a playlist's new name and gives it. */
    private void renamePlaylist(String playlistId) {
        store.state()
                .playlist(playlistId)
                .ifPresent(playlist -> ask(Dialog.name(
                        font,
                        new Box(0, 0, width, height),
                        Component.translatable("spoticraft.player.playlist.rename.title"),
                        Component.translatable("spoticraft.player.playlist.rename.save"),
                        playlist.name(),
                        playlist.name(),
                        Playlist.NAME_LIMIT,
                        name -> store.dispatch(new LibraryIntent.RenamePlaylist(playlistId, name)))));
    }

    private TrackList trackList(Box list) {
        TrackList shown = tracks;
        if (shown == null) {
            shown = new TrackList(
                    list,
                    font,
                    store::state,
                    covers,
                    () -> query,
                    store::dispatch,
                    this::openTrackMenu,
                    drag,
                    this::dropTrack,
                    this::open);
            tracks = shown;
        } else {
            shown.setRectangle(list.width(), list.height(), list.x(), list.y());
        }
        return shown;
    }

    /** The rows of the settings page, as the settings are now. */
    private List<SettingRow> settingRows() {
        List<SettingRow> rows = new ArrayList<>();
        rows.add(new SettingRow.Section(Component.translatable("spoticraft.player.settings.playback")));
        rows.add(new SettingRow.Toggle(
                Component.translatable("spoticraft.player.settings.pause_with_game"),
                Component.translatable("spoticraft.player.settings.pause_with_game.description"),
                () -> preferences.current().playback().pauseWithGame(),
                () -> preferences.update(settings -> settings.withPlayback(settings.playback()
                        .withPauseWithGame(!settings.playback().pauseWithGame())))));
        rows.add(new SettingRow.Toggle(
                Component.translatable("spoticraft.player.settings.keep_after_world"),
                Component.translatable("spoticraft.player.settings.keep_after_world.description"),
                () -> preferences.current().playback().keepAfterWorld(),
                () -> preferences.update(settings -> settings.withPlayback(settings.playback()
                        .withKeepAfterWorld(!settings.playback().keepAfterWorld())))));
        rows.add(new SettingRow.Toggle(
                Component.translatable("spoticraft.player.settings.subtitles"),
                Component.translatable("spoticraft.player.settings.subtitles.description"),
                () -> preferences.current().playback().subtitles(),
                () -> preferences.update(settings -> settings.withPlayback(
                        settings.playback().withSubtitles(!settings.playback().subtitles())))));
        rows.add(new SettingRow.Toggle(
                Component.translatable("spoticraft.player.settings.resume"),
                Component.translatable("spoticraft.player.settings.resume.description"),
                () -> preferences.current().playback().resume(),
                () -> preferences.update(settings -> settings.withPlayback(
                        settings.playback().withResume(!settings.playback().resume())))));
        rows.add(new SettingRow.Section(Component.translatable("spoticraft.player.settings.library")));
        rows.add(new SettingRow.Action(
                Component.translatable("spoticraft.player.settings.folder"),
                () -> Component.literal(preferences.libraryFolder().toString()),
                Component.translatable("spoticraft.player.settings.folder.open"),
                this::openLibraryFolder));
        List<Settings.Library> places = List.of(Settings.Library.GLOBAL, Settings.Library.INSTANCE);
        rows.add(new SettingRow.Choice(
                Component.translatable("spoticraft.player.settings.location"),
                Component.translatable("spoticraft.player.settings.location.restart"),
                List.of(
                        Component.translatable("spoticraft.player.settings.location.global"),
                        Component.translatable("spoticraft.player.settings.location.instance")),
                () -> places.indexOf(preferences.current().library()),
                picked -> preferences.update(settings -> settings.withLibrary(places.get(picked)))));
        rows.add(new SettingRow.Action(
                Component.translatable("spoticraft.player.settings.history"),
                () -> Component.translatable("spoticraft.player.settings.history.description"),
                Component.translatable("spoticraft.player.settings.history.clear"),
                this::clearHistory));
        return rows;
    }

    /** Asks before forgetting every listen. */
    private void clearHistory() {
        ask(Dialog.confirm(
                font,
                new Box(0, 0, width, height),
                Component.translatable("spoticraft.player.settings.history.confirm.title"),
                Component.translatable("spoticraft.player.settings.history.confirm.message"),
                Component.translatable("spoticraft.player.settings.history.confirm"),
                Component.translatable("spoticraft.player.dialog.cancel"),
                () -> store.dispatch(new LibraryIntent.ClearHistory())));
    }

    /** Shows the library's folder in the system's file manager. */
    private void openLibraryFolder() {
        Path folder = preferences.libraryFolder();
        try {
            Files.createDirectories(folder);
        } catch (IOException e) {
            // The file manager says so itself when the folder is missing.
        }
        Blaze3D.openPath(folder);
    }

    /** A list of albums, composers or playlists that opens the page of the row the player clicks. */
    private EntryList entryList(Box list, Supplier<List<LibraryEntries.Entry>> entries, Component empty) {
        return new EntryList(list, font, covers, entries, () -> query, empty, this::open);
    }

    private void openComposer(Composer composer) {
        open(new TrackCollection.OfComposer(composer.id()));
    }

    /** A composer's tracks grouped by album as the library groups them, kept while the composer stays open. */
    private TrackList composerList(Box list, TrackCollection.OfComposer composer) {
        TrackList shown = composerTracks;
        if (shown == null || !composer.equals(shownComposer)) {
            shown = new TrackList(
                            list,
                            font,
                            store::state,
                            covers,
                            () -> query,
                            store::dispatch,
                            this::openTrackMenu,
                            drag,
                            this::dropTrack,
                            this::open)
                    .scoped(composer::includes);
            composerTracks = shown;
            shownComposer = composer;
        } else {
            shown.setRectangle(list.width(), list.height(), list.x(), list.y());
        }
        return shown;
    }

    /** Shows a collection in the main panel, or the library for null. */
    private void open(@Nullable TrackCollection collection) {
        if (!Objects.equals(collection, view.collection()) || view.stats() || view.settings()) {
            view.open(collection);
            rebuildWidgets();
        }
    }

    /** Shows the listening statistics, worked out anew for the period picked last. */
    private void openStats() {
        store.dispatch(new LibraryIntent.ShowStats(store.state().statsPeriod()));
        if (!view.stats()) {
            view.openStats();
            rebuildWidgets();
        }
    }

    private void openPlaylist(String playlistId) {
        open(new TrackCollection.OfPlaylist(playlistId));
    }

    private void toggleUpNext() {
        view.setUpNextOpen(!view.upNextOpen());
        rebuildWidgets();
    }

    private void openTrackMenu(String trackId, double mouseX, double mouseY) {
        List<PopupMenu.Entry> playlists = new ArrayList<>();
        playlists.add(new PopupMenu.Entry(
                Component.translatable("spoticraft.player.menu.new_playlist"), () -> newPlaylist(List.of(trackId))));
        for (Playlist playlist : store.state().playlists()) {
            playlists.add(new PopupMenu.Entry(
                    Component.literal(playlist.name()), () -> addToPlaylist(playlist.id(), trackId)));
        }
        LibraryState current = store.state();
        boolean blocked = current.blocks(trackId);
        List<PopupMenu.Entry> entries = new ArrayList<>();
        // A track that never plays has no place in the queue.
        if (!blocked) {
            entries.add(entry("play_next", new LibraryIntent.PlayNext(trackId)));
            entries.add(entry("add_to_queue", new LibraryIntent.AddToQueue(trackId)));
        }
        entries.add(
                current.likes(trackId)
                        ? entry("unlike", new LibraryIntent.Unlike(trackId))
                        : entry("like", new LibraryIntent.Like(trackId)));
        entries.add(PopupMenu.Entry.more(Component.translatable("spoticraft.player.menu.add_to_playlist"), playlists));
        entries.add(
                blocked
                        ? entry("allow", new LibraryIntent.Allow(trackId))
                        : entry("block", new LibraryIntent.Block(trackId)));
        current.track(trackId)
                .map(Track::album)
                .ifPresent(album -> entries.add(new PopupMenu.Entry(
                        Component.translatable("spoticraft.player.menu.go_to_album"),
                        () -> open(new TrackCollection.OfAlbum(album.id())))));
        current.track(trackId).map(Track::composers).ifPresent(composers -> {
            Component label = Component.translatable("spoticraft.player.menu.go_to_composer");
            if (composers.size() == 1) {
                entries.add(new PopupMenu.Entry(label, () -> openComposer(composers.getFirst())));
            } else if (composers.size() > 1) {
                entries.add(PopupMenu.Entry.more(
                        label,
                        composers.stream()
                                .map(composer -> new PopupMenu.Entry(
                                        Component.literal(composer.name()), () -> openComposer(composer)))
                                .toList()));
            }
        });
        current.track(trackId)
                .filter(track -> track.source().equals(ImportedMusic.SOURCE_ID))
                .ifPresent(track -> entries.add(new PopupMenu.Entry(
                        Component.translatable("spoticraft.player.menu.delete_imported"),
                        () -> deleteImported(track))));
        openMenu(entries, mouseX, mouseY);
    }

    /** Asks before deleting the library's copy of an imported track. */
    private void deleteImported(Track track) {
        ask(Dialog.confirm(
                font,
                new Box(0, 0, width, height),
                Component.translatable("spoticraft.player.your_music.delete.title"),
                Component.translatable("spoticraft.player.your_music.delete.message", track.title()),
                Component.translatable("spoticraft.player.your_music.delete"),
                Component.translatable("spoticraft.player.dialog.cancel"),
                () -> store.dispatch(new LibraryIntent.DeleteImported(track.id()))));
    }

    private PopupMenu.Entry entry(String key, LibraryIntent intent) {
        return new PopupMenu.Entry(
                Component.translatable("spoticraft.player.menu." + key), () -> store.dispatch(intent));
    }

    private void openMenu(List<PopupMenu.Entry> entries, double mouseX, double mouseY) {
        menu = new PopupMenu(font, entries, (int) mouseX, (int) mouseY, new Box(0, 0, width, height));
    }

    /**
     * Adds a track dropped on a playlist in the sidebar to it, and likes a track dropped on the liked tracks. A track
     * dropped anywhere else stays where it was.
     */
    private void dropTrack(String trackId, double mouseX, double mouseY) {
        Sidebar side = sidebar;
        if (side != null && side.onLiked(mouseX, mouseY)) {
            store.dispatch(new LibraryIntent.Like(trackId));
            return;
        }
        String playlistId = side == null ? null : side.playlistIdAt(mouseX, mouseY);
        if (playlistId != null) {
            addToPlaylist(playlistId, trackId);
        }
    }

    /** Adds a track to a playlist, asking first when the playlist has it already. */
    private void addToPlaylist(String playlistId, String trackId) {
        Playlist playlist = store.state().playlist(playlistId).orElse(null);
        if (playlist == null) {
            return;
        }
        LibraryIntent add = new LibraryIntent.AddToPlaylist(playlistId, trackId);
        if (!playlist.contains(trackId)) {
            store.dispatch(add);
            return;
        }
        ask(Dialog.confirm(
                font,
                new Box(0, 0, width, height),
                Component.translatable("spoticraft.player.playlist.duplicate.title"),
                Component.translatable("spoticraft.player.playlist.duplicate", playlist.name()),
                Component.translatable("spoticraft.player.playlist.duplicate.add"),
                Component.translatable("spoticraft.player.playlist.duplicate.skip"),
                () -> store.dispatch(add)));
    }

    /**
     * Asks for the name of a new playlist, makes it and opens it.
     *
     * @param tracks the IDs of the tracks it starts with
     */
    private void newPlaylist(List<String> tracks) {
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
                name -> store.dispatch(new LibraryIntent.CreatePlaylist(name, tracks, this::openPlaylist))));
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
            for (Chip chip : chips()) {
                if (chip.box().contains(event.x(), event.y())) {
                    if (!view.library() || view.filter() != chip.filter()) {
                        view.openLibrary(chip.filter());
                        rebuildWidgets();
                    }
                    return true;
                }
            }
            PlaybackBar playback = bar;
            TrackCollection link = playback == null ? null : playback.linkAt(event.x(), event.y());
            if (link != null && event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
                open(link);
                return true;
            }
            return super.mouseClicked(event, doubleClick);
        }
        menu = open.click(event.x(), event.y()) ? open : null;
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
        field.setResponder(value -> {
            query = value;
            // The search looks through the library, so typing there brings the library back.
            if (!value.isBlank() && !view.library()) {
                searching = true;
                open(null);
            }
        });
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
        // While a menu or a dialog covers the screen, what lies behind it does not light up under the pointer.
        boolean covered = menu != null || dialog() != null;
        int behindX = covered ? -1 : mouseX;
        int behindY = covered ? -1 : mouseY;
        super.extractRenderState(graphics, behindX, behindY, partialTick);
        if (playback != null) {
            playback.draw(graphics, behindX, behindY);
        }
        drawFilters(graphics, behindX, behindY);
        drawHeading(graphics);
        PopupMenu open = menu;
        if (open != null) {
            open.draw(graphics, mouseX, mouseY);
        }
        drag.draw(graphics, font, mouseX, mouseY);
        Dialog asking = dialog();
        if (asking != null) {
            asking.draw(graphics, new Box(0, 0, width, height), mouseX, mouseY, partialTick);
        }
    }

    /** The chips beside the search field that pick what the library lists. The library's own chip shows on. */
    private void drawFilters(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        for (Chip chip : chips()) {
            Box box = chip.box();
            Component label = chip.filter().label();
            boolean on = view.library() && view.filter() == chip.filter();
            if (on) {
                graphics.fill(box.x(), box.y(), box.right(), box.bottom(), Theme.LIGHT);
            } else {
                graphics.outline(box.x(), box.y(), box.width(), box.height(), Theme.BORDER);
                if (box.contains(mouseX, mouseY)) {
                    graphics.fill(box.x(), box.y(), box.right(), box.bottom(), Theme.HOVER);
                }
            }
            int textY = box.y() + (box.height() - font.lineHeight) / 2 + 1;
            graphics.text(font, label, box.x() + 5, textY, on ? Theme.ON_LIGHT : Theme.TEXT_MUTED, false);
        }
    }

    /** How much room the chips take beside the search field, with the gap before them. */
    private int chipsWidth() {
        int width = 8 - 4;
        for (LibraryFilter filter : LibraryFilter.values()) {
            width += font.width(filter.label()) + 10 + 4;
        }
        return width;
    }

    /**
     * Where each chip shows: beside the search field, or below it on as many rows as they take when there is no room
     * beside it.
     */
    private List<Chip> chips() {
        List<Chip> chips = new ArrayList<>();
        int x = chipsBelow ? search.x() : search.right() + 8;
        int y = chipsBelow ? search.bottom() + 4 : search.y() + 1;
        int right = layout.main().right() - PADDING;
        for (LibraryFilter filter : LibraryFilter.values()) {
            Box chip = new Box(x, y, font.width(filter.label()) + 10, SEARCH_HEIGHT - 2);
            if (chip.right() > right && chipsBelow && x > search.x()) {
                x = search.x();
                y = chip.bottom() + 3;
                chip = new Box(x, y, chip.width(), chip.height());
            }
            if (chip.right() > right) {
                break;
            }
            chips.add(new Chip(filter, chip));
            x = chip.right() + 4;
        }
        return chips;
    }

    /** A chip and where it shows. */
    private record Chip(LibraryFilter filter, Box box) {}

    private void drawHeading(GuiGraphicsExtractor graphics) {
        LibraryState current = store.state();
        TrackCollection collection = view.collection();
        if (collection != null && collection.exists(current)) {
            int count = collection.tracks(current).size();
            drawTitle(
                    graphics,
                    collection.title(current),
                    Component.translatable(count == 1 ? "spoticraft.player.track" : "spoticraft.player.tracks", count));
            return;
        }
        if (view.stats()) {
            drawTitle(
                    graphics,
                    Component.translatable("spoticraft.player.stats"),
                    Component.translatable("spoticraft.player.stats.subtitle"));
            return;
        }
        if (view.settings()) {
            drawTitle(
                    graphics,
                    Component.translatable("spoticraft.player.settings"),
                    Component.translatable("spoticraft.player.settings.subtitle"));
            return;
        }
        List<AlbumGroup> albums = store.state().albums();
        int tracks = albums.stream().mapToInt(group -> group.tracks().size()).sum();
        long releases = albums.stream().filter(group -> group.album() != null).count();
        drawTitle(
                graphics,
                Component.translatable("spoticraft.player.library"),
                Component.translatable("spoticraft.player.counts", tracks, releases));
    }

    /** The main panel's title, large, with what it holds beside it. */
    private void drawTitle(GuiGraphicsExtractor graphics, Component title, Component counts) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(heading.x(), heading.y() + 2);
        graphics.pose().scale(HEADING_SCALE, HEADING_SCALE);
        graphics.text(font, title, 0, 0, Theme.TEXT, false);
        graphics.pose().popMatrix();
        int x = heading.x() + (int) (font.width(title) * HEADING_SCALE) + 8;
        graphics.text(font, counts, x, heading.y() + 6, Theme.TEXT_FAINT, false);
    }

    /** What the sidebar's lines lead to. */
    private final class SidebarActions implements Sidebar.Actions {
        @Override
        public void openLibrary() {
            open(null);
        }

        @Override
        public void openYourMusic() {
            open(new TrackCollection.YourMusic());
        }

        @Override
        public void openLiked() {
            open(new TrackCollection.Liked());
        }

        @Override
        public void openRecent() {
            open(new TrackCollection.Recent());
        }

        @Override
        public void openStats() {
            PlayerScreen.this.openStats();
        }

        @Override
        public void openSettings() {
            if (!view.settings()) {
                view.openSettings();
                rebuildWidgets();
            }
        }

        @Override
        public void openMix(Mix mix) {
            open(new TrackCollection.OfMix(mix));
        }

        @Override
        public void openNeverPlay() {
            open(new TrackCollection.NeverPlayed());
        }

        @Override
        public void openPlaylist(String playlistId) {
            PlayerScreen.this.openPlaylist(playlistId);
        }

        @Override
        public void newPlaylist() {
            PlayerScreen.this.newPlaylist(List.of());
        }

        @Override
        public void playlistMenu(String playlistId, double mouseX, double mouseY) {
            openPlaylistMenu(playlistId, mouseX, mouseY);
        }

        @Override
        public void sortPlaylists(PlaylistSort sort) {
            store.dispatch(new LibraryIntent.SortPlaylists(sort));
        }

        @Override
        public void movePlaylist(int from, int to, String playlistId) {
            store.dispatch(new LibraryIntent.MovePlaylist(from, to, playlistId));
        }
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    private static void panel(GuiGraphicsExtractor graphics, Box box, int fill) {
        Paint.panel(graphics, box.x(), box.y(), box.width(), box.height(), fill);
    }
}
