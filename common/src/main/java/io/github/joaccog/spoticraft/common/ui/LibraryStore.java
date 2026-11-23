package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.api.event.EventBus;
import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.catalog.Catalog;
import io.github.joaccog.spoticraft.core.catalog.CatalogUpdated;
import io.github.joaccog.spoticraft.core.catalog.Track;
import io.github.joaccog.spoticraft.core.collections.Likes;
import io.github.joaccog.spoticraft.core.collections.LikesChanged;
import io.github.joaccog.spoticraft.core.collections.NeverPlay;
import io.github.joaccog.spoticraft.core.collections.NeverPlayChanged;
import io.github.joaccog.spoticraft.core.collections.Playlist;
import io.github.joaccog.spoticraft.core.collections.Playlists;
import io.github.joaccog.spoticraft.core.collections.PlaylistsChanged;
import io.github.joaccog.spoticraft.core.context.AdjustmentsChanged;
import io.github.joaccog.spoticraft.core.context.GameMusicAdjustments;
import io.github.joaccog.spoticraft.core.insights.ListeningStatistics;
import io.github.joaccog.spoticraft.core.insights.RecentlyPlayed;
import io.github.joaccog.spoticraft.core.insights.RecentlyPlayedChanged;
import io.github.joaccog.spoticraft.core.insights.StatsChanged;
import io.github.joaccog.spoticraft.core.playback.AutoMusicChanged;
import io.github.joaccog.spoticraft.core.playback.PlaybackEnded;
import io.github.joaccog.spoticraft.core.playback.PlaybackEvent;
import io.github.joaccog.spoticraft.core.playback.PlaybackFailed;
import io.github.joaccog.spoticraft.core.playback.PlaybackProgress;
import io.github.joaccog.spoticraft.core.playback.PlaybackStarted;
import io.github.joaccog.spoticraft.core.playback.Player;
import io.github.joaccog.spoticraft.core.playback.PlayerQueue;
import io.github.joaccog.spoticraft.core.playback.SituationalMusic;
import io.github.joaccog.spoticraft.core.playback.TransportEvent;
import io.github.joaccog.spoticraft.core.playback.UpNextChanged;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import org.jspecify.annotations.Nullable;

/**
 * Keeps the library screen's {@link LibraryState} and carries out its {@link LibraryIntent}s (ADR-0005). It follows
 * the catalog, the player and the listener's collections on the event bus and swaps in a new snapshot on every change, so the render thread
 * always reads a whole, consistent state. Between changes the screen works out the position from the progress.
 */
@Singleton
public final class LibraryStore {
    private final Catalog catalog;
    private final Player player;
    private final PlayerQueue queue;
    private final Playlists playlists;
    private final Likes likes;
    private final NeverPlay neverPlay;
    private final RecentlyPlayed recentlyPlayed;
    private final ListeningStatistics statistics;
    private final SituationalMusic situational;
    private final GameMusicAdjustments adjustments;
    private final EventBus events;
    private final AtomicReference<LibraryState> state = new AtomicReference<>(LibraryState.EMPTY);

    @Inject
    public LibraryStore(
            Catalog catalog,
            Player player,
            PlayerQueue queue,
            Playlists playlists,
            Likes likes,
            NeverPlay neverPlay,
            RecentlyPlayed recentlyPlayed,
            ListeningStatistics statistics,
            SituationalMusic situational,
            GameMusicAdjustments adjustments,
            EventBus events) {
        this.catalog = catalog;
        this.player = player;
        this.queue = queue;
        this.playlists = playlists;
        this.likes = likes;
        this.neverPlay = neverPlay;
        this.recentlyPlayed = recentlyPlayed;
        this.statistics = statistics;
        this.situational = situational;
        this.adjustments = adjustments;
        this.events = events;
    }

    /**
     * Starts following the catalog, the player, its queue, the listener's collections and what they played lately. Call
     * it once.
     */
    public void start() {
        state.updateAndGet(current -> current.withAlbums(AlbumGroup.of(catalog.tracks()))
                .withModes(queue.modes())
                .withUpNext(queue.upNext())
                .withPlaylists(playlists.shown(), playlists.sort())
                .withLiked(likes.liked())
                .withNeverPlay(neverPlay.blocked())
                .withRecent(recentlyPlayed.tracks())
                .withAdjustments(adjustments.adjustments()));
        events.subscribe(
                CatalogUpdated.class,
                updated -> state.updateAndGet(current -> current.withAlbums(AlbumGroup.of(catalog.tracks()))));
        events.subscribe(PlaybackEvent.class, event -> state.updateAndGet(current -> follow(current, event)));
        events.subscribe(
                TransportEvent.class,
                event -> state.updateAndGet(current -> Objects.equals(current.playing(), event.trackId())
                        ? current.withProgress(progress(event.trackId()))
                        : current));
        events.subscribe(
                UpNextChanged.class, changed -> state.updateAndGet(current -> current.withUpNext(changed.upNext())));
        // The playlists are read again rather than taken from the event, so a late event never brings back an older
        // state than the one shown after a change made here.
        events.subscribe(PlaylistsChanged.class, changed -> followPlaylists());
        events.subscribe(LikesChanged.class, changed -> followLikes());
        events.subscribe(NeverPlayChanged.class, changed -> followNeverPlay());
        events.subscribe(
                RecentlyPlayedChanged.class,
                changed -> state.updateAndGet(current -> current.withRecent(recentlyPlayed.tracks())));
        events.subscribe(
                StatsChanged.class, changed -> state.updateAndGet(current -> current.withStats(changed.stats())));
        events.subscribe(AdjustmentsChanged.class, changed -> followAdjustments());
        events.subscribe(
                AutoMusicChanged.class,
                changed -> state.updateAndGet(
                        current -> current.withAuto(situational.playing().orElse(null))));
    }

    /** The current snapshot. */
    public LibraryState state() {
        return state.get();
    }

    public void dispatch(LibraryIntent intent) {
        switch (intent) {
            case LibraryIntent.PlayTrack play -> queue.play(play.list(), play.trackId());
            case LibraryIntent.Stop stop -> player.stop();
            case LibraryIntent.TogglePause toggle -> togglePause();
            case LibraryIntent.Next next -> {
                // With nothing of the listener's left, next is another track of the situation.
                if (!queue.next()) {
                    situational.skip();
                }
            }
            case LibraryIntent.Previous previous -> queue.previous();
            case LibraryIntent.Seek seek -> player.seek(seek.position());
            case LibraryIntent.ToggleShuffle toggle -> {
                queue.shuffle(!queue.modes().shuffle());
                state.updateAndGet(current -> current.withModes(queue.modes()));
            }
            case LibraryIntent.CycleRepeat cycle -> {
                queue.repeat(queue.modes().repeat().next());
                state.updateAndGet(current -> current.withModes(queue.modes()));
            }
            case LibraryIntent.AddToQueue add -> queue.add(add.trackId());
            case LibraryIntent.PlayNext next -> queue.addNext(next.trackId());
            case LibraryIntent.RemoveQueued remove -> queue.remove(remove.place(), remove.trackId());
            case LibraryIntent.MoveQueued move -> queue.move(move.from(), move.to(), move.trackId());
            case LibraryIntent.JumpToQueued jump -> queue.jumpToQueued(jump.place(), jump.trackId());
            case LibraryIntent.JumpAhead jump -> queue.jumpAhead(jump.steps(), jump.trackId());
            case LibraryIntent.PlayFrom play -> queue.play(play.list(), play.place());
            case LibraryIntent.PlayAll play -> queue.playAll(play.list());
            case LibraryIntent.CreatePlaylist create -> {
                Playlist made = playlists.create(create.name());
                create.tracks().forEach(trackId -> playlists.add(made.id(), trackId));
                followPlaylists();
                create.created().accept(made.id());
            }
            case LibraryIntent.RenamePlaylist rename ->
                changePlaylists(playlists.rename(rename.playlistId(), rename.name()));
            case LibraryIntent.DeletePlaylist delete -> changePlaylists(playlists.delete(delete.playlistId()));
            case LibraryIntent.AddToPlaylist add -> changePlaylists(playlists.add(add.playlistId(), add.trackId()));
            case LibraryIntent.RemoveFromPlaylist remove ->
                changePlaylists(playlists.remove(remove.playlistId(), remove.place(), remove.trackId()));
            case LibraryIntent.MovePlaylistTrack move ->
                changePlaylists(playlists.move(move.playlistId(), move.from(), move.to(), move.trackId()));
            case LibraryIntent.SortPlaylists sort -> {
                playlists.sort(sort.sort());
                followPlaylists();
            }
            case LibraryIntent.MovePlaylist move ->
                changePlaylists(playlists.reorder(move.from(), move.to(), move.playlistId()));
            case LibraryIntent.Like like -> {
                likes.like(like.trackId());
                followLikes();
            }
            case LibraryIntent.Unlike unlike -> {
                likes.unlike(unlike.trackId());
                followLikes();
            }
            case LibraryIntent.MoveLiked move -> {
                likes.move(move.from(), move.to(), move.trackId());
                followLikes();
            }
            case LibraryIntent.Block block -> block(block.trackId());
            case LibraryIntent.ShowStats show -> {
                state.updateAndGet(current -> current.withStatsPeriod(show.period()));
                statistics.request(show.period());
            }
            case LibraryIntent.Allow allow -> {
                neverPlay.allow(allow.trackId());
                followNeverPlay();
            }
            case LibraryIntent.UsePlaylistHere use -> {
                adjustments.usePlaylist(use.place(), use.playlistId(), use.use());
                followAdjustments();
            }
            case LibraryIntent.RemovePlaylistHere remove -> {
                adjustments.removePlaylist(remove.place());
                followAdjustments();
            }
            case LibraryIntent.LeaveOut leave -> {
                adjustments.leaveOut(leave.place(), leave.trackId());
                followAdjustments();
            }
            case LibraryIntent.BringBack bring -> {
                adjustments.bringBack(bring.place(), bring.trackId());
                followAdjustments();
            }
            case LibraryIntent.ResetPlace reset -> {
                adjustments.reset(reset.place());
                followAdjustments();
            }
        }
    }

    /** Never plays a track again. When it is the one playing, the player goes on to the next track, or stops. */
    private void block(String trackId) {
        neverPlay.block(trackId);
        followNeverPlay();
        if (player.playing().map(Track::id).filter(trackId::equals).isPresent() && !queue.next()) {
            player.stop();
        }
    }

    /** Shows a change to the playlists at once, so the screen never draws the state from before it. */
    private void changePlaylists(boolean changed) {
        if (changed) {
            followPlaylists();
        }
    }

    private void followLikes() {
        state.updateAndGet(current -> current.withLiked(likes.liked()));
    }

    // Read again rather than taken from the event, as with the playlists.
    private void followAdjustments() {
        state.updateAndGet(current -> current.withAdjustments(adjustments.adjustments()));
    }

    private void followNeverPlay() {
        state.updateAndGet(current -> current.withNeverPlay(neverPlay.blocked()));
    }

    private void followPlaylists() {
        state.updateAndGet(current -> current.withPlaylists(playlists.shown(), playlists.sort()));
    }

    private void togglePause() {
        boolean paused = player.progress().map(PlaybackProgress::paused).orElse(false);
        if (paused) {
            player.resume();
        } else {
            player.pause();
        }
    }

    private LibraryState follow(LibraryState current, PlaybackEvent event) {
        return switch (event) {
            case PlaybackStarted started ->
                current.withNowPlaying(catalog.track(started.trackId()).orElse(null), progress(started.trackId()));
            case PlaybackEnded ended -> stopped(current, ended.trackId());
            case PlaybackFailed failed -> stopped(current, failed.trackId());
        };
    }

    /** Where the player stands in a track, unless it has moved on to another one meanwhile. */
    private @Nullable PlaybackProgress progress(String trackId) {
        return player.progress()
                .filter(progress -> progress.trackId().equals(trackId))
                .orElse(null);
    }

    /** Clears the playing track, unless another one started meanwhile. */
    private static LibraryState stopped(LibraryState current, String trackId) {
        return Objects.equals(current.playing(), trackId) ? current.withNowPlaying(null, null) : current;
    }
}
