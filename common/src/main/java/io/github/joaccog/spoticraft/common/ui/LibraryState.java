package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.catalog.Track;
import io.github.joaccog.spoticraft.core.collections.Playlist;
import io.github.joaccog.spoticraft.core.collections.PlaylistSort;
import io.github.joaccog.spoticraft.core.insights.ListeningStats;
import io.github.joaccog.spoticraft.core.insights.RecentTrack;
import io.github.joaccog.spoticraft.core.insights.StatsPeriod;
import io.github.joaccog.spoticraft.core.playback.PlayModes;
import io.github.joaccog.spoticraft.core.playback.PlaybackProgress;
import io.github.joaccog.spoticraft.core.playback.UpNext;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * What the library screen shows, as one immutable snapshot (ADR-0005). The screen draws whichever snapshot is current
 * and never changes it.
 *
 * @param albums every track, grouped by album
 * @param nowPlaying the track that is playing or paused, or null when there is none
 * @param progress where the player stands in that track, or null until it knows
 * @param modes how the player goes through the list it plays
 * @param upNext what plays after the current track
 * @param playlists the listener's playlists, in the order they list
 * @param playlistSort how the playlists are sorted
 * @param liked the IDs of the liked tracks, in the listener's order
 * @param neverPlay the IDs of the tracks the listener never wants to hear, the latest first
 * @param recent the tracks played lately, each once, the latest first
 * @param statsPeriod the period the listener asked statistics for
 * @param stats the statistics worked out last, which may still be of an earlier period
 */
public record LibraryState(
        List<AlbumGroup> albums,
        @Nullable Track nowPlaying,
        @Nullable PlaybackProgress progress,
        PlayModes modes,
        UpNext upNext,
        List<Playlist> playlists,
        PlaylistSort playlistSort,
        List<String> liked,
        List<String> neverPlay,
        List<RecentTrack> recent,
        StatsPeriod statsPeriod,
        ListeningStats stats) {
    public static final LibraryState EMPTY = new LibraryState(
            List.of(),
            null,
            null,
            PlayModes.DEFAULT,
            UpNext.EMPTY,
            List.of(),
            PlaylistSort.RECENT,
            List.of(),
            List.of(),
            List.of(),
            StatsPeriod.WEEK,
            ListeningStats.empty(StatsPeriod.WEEK));

    public LibraryState {
        albums = List.copyOf(albums);
        playlists = List.copyOf(playlists);
        liked = List.copyOf(liked);
        neverPlay = List.copyOf(neverPlay);
        recent = List.copyOf(recent);
    }

    /** Whether the listener likes a track. */
    public boolean likes(String trackId) {
        return liked.contains(trackId);
    }

    /** Whether the listener never wants to hear a track. */
    public boolean blocks(String trackId) {
        return neverPlay.contains(trackId);
    }

    /** The track with an ID, unless the catalog does not have it. */
    public Optional<Track> track(String id) {
        return albums.stream()
                .flatMap(group -> group.tracks().stream())
                .filter(track -> track.id().equals(id))
                .findFirst();
    }

    /** The playlist with an ID, unless it is gone. */
    public Optional<Playlist> playlist(String id) {
        return playlists.stream().filter(playlist -> playlist.id().equals(id)).findFirst();
    }

    /** The ID of the track that is playing or paused, or null when there is none. */
    public @Nullable String playing() {
        return nowPlaying == null ? null : nowPlaying.id();
    }

    /** Whether the listener paused the track. */
    public boolean paused() {
        return progress != null && progress.paused();
    }

    LibraryState withAlbums(List<AlbumGroup> albums) {
        return new LibraryState(
                albums,
                nowPlaying,
                progress,
                modes,
                upNext,
                playlists,
                playlistSort,
                liked,
                neverPlay,
                recent,
                statsPeriod,
                stats);
    }

    LibraryState withNowPlaying(@Nullable Track nowPlaying, @Nullable PlaybackProgress progress) {
        return new LibraryState(
                albums,
                nowPlaying,
                progress,
                modes,
                upNext,
                playlists,
                playlistSort,
                liked,
                neverPlay,
                recent,
                statsPeriod,
                stats);
    }

    LibraryState withProgress(@Nullable PlaybackProgress progress) {
        return new LibraryState(
                albums,
                nowPlaying,
                progress,
                modes,
                upNext,
                playlists,
                playlistSort,
                liked,
                neverPlay,
                recent,
                statsPeriod,
                stats);
    }

    LibraryState withModes(PlayModes modes) {
        return new LibraryState(
                albums,
                nowPlaying,
                progress,
                modes,
                upNext,
                playlists,
                playlistSort,
                liked,
                neverPlay,
                recent,
                statsPeriod,
                stats);
    }

    LibraryState withUpNext(UpNext upNext) {
        return new LibraryState(
                albums,
                nowPlaying,
                progress,
                modes,
                upNext,
                playlists,
                playlistSort,
                liked,
                neverPlay,
                recent,
                statsPeriod,
                stats);
    }

    LibraryState withPlaylists(List<Playlist> playlists, PlaylistSort playlistSort) {
        return new LibraryState(
                albums,
                nowPlaying,
                progress,
                modes,
                upNext,
                playlists,
                playlistSort,
                liked,
                neverPlay,
                recent,
                statsPeriod,
                stats);
    }

    LibraryState withLiked(List<String> liked) {
        return new LibraryState(
                albums,
                nowPlaying,
                progress,
                modes,
                upNext,
                playlists,
                playlistSort,
                liked,
                neverPlay,
                recent,
                statsPeriod,
                stats);
    }

    LibraryState withNeverPlay(List<String> neverPlay) {
        return new LibraryState(
                albums,
                nowPlaying,
                progress,
                modes,
                upNext,
                playlists,
                playlistSort,
                liked,
                neverPlay,
                recent,
                statsPeriod,
                stats);
    }

    LibraryState withRecent(List<RecentTrack> recent) {
        return new LibraryState(
                albums,
                nowPlaying,
                progress,
                modes,
                upNext,
                playlists,
                playlistSort,
                liked,
                neverPlay,
                recent,
                statsPeriod,
                stats);
    }

    LibraryState withStatsPeriod(StatsPeriod statsPeriod) {
        return new LibraryState(
                albums,
                nowPlaying,
                progress,
                modes,
                upNext,
                playlists,
                playlistSort,
                liked,
                neverPlay,
                recent,
                statsPeriod,
                stats);
    }

    LibraryState withStats(ListeningStats stats) {
        return new LibraryState(
                albums,
                nowPlaying,
                progress,
                modes,
                upNext,
                playlists,
                playlistSort,
                liked,
                neverPlay,
                recent,
                statsPeriod,
                stats);
    }
}
