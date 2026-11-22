package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.catalog.Place;
import io.github.joaccog.spoticraft.core.catalog.Track;
import io.github.joaccog.spoticraft.core.collections.Playlist;
import io.github.joaccog.spoticraft.core.collections.PlaylistSort;
import io.github.joaccog.spoticraft.core.context.PlaceAdjustment;
import io.github.joaccog.spoticraft.core.insights.ListeningStats;
import io.github.joaccog.spoticraft.core.insights.RecentTrack;
import io.github.joaccog.spoticraft.core.insights.StatsPeriod;
import io.github.joaccog.spoticraft.core.playback.AutoTrack;
import io.github.joaccog.spoticraft.core.playback.PlayModes;
import io.github.joaccog.spoticraft.core.playback.PlaybackProgress;
import io.github.joaccog.spoticraft.core.playback.UpNext;
import java.util.List;
import java.util.Map;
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
 * @param auto the track Spoticraft plays for the situation in the game, or null when it plays none
 * @param adjustments what the listener changed in the music of each place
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
        ListeningStats stats,
        @Nullable AutoTrack auto,
        Map<Place, PlaceAdjustment> adjustments) {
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
            ListeningStats.empty(StatsPeriod.WEEK),
            null,
            Map.of());

    public LibraryState {
        albums = List.copyOf(albums);
        playlists = List.copyOf(playlists);
        liked = List.copyOf(liked);
        neverPlay = List.copyOf(neverPlay);
        recent = List.copyOf(recent);
        adjustments = Map.copyOf(adjustments);
    }

    /** What the listener changed in the music of a place, or {@link PlaceAdjustment#NONE}. */
    public PlaceAdjustment adjustment(Place place) {
        return adjustments.getOrDefault(place, PlaceAdjustment.NONE);
    }

    /** Whether the listener likes a track. */
    public boolean likes(String trackId) {
        return liked.contains(trackId);
    }

    /** Whether the listener never wants to hear a track. */
    public boolean blocks(String trackId) {
        return neverPlay.contains(trackId);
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
                stats,
                auto,
                adjustments);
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
                stats,
                auto,
                adjustments);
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
                stats,
                auto,
                adjustments);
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
                stats,
                auto,
                adjustments);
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
                stats,
                auto,
                adjustments);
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
                stats,
                auto,
                adjustments);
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
                stats,
                auto,
                adjustments);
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
                stats,
                auto,
                adjustments);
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
                stats,
                auto,
                adjustments);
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
                stats,
                auto,
                adjustments);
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
                stats,
                auto,
                adjustments);
    }

    LibraryState withAuto(@Nullable AutoTrack auto) {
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
                stats,
                auto,
                adjustments);
    }

    /** The place whose music Spoticraft plays now for the situation, or null while it plays something else. */
    public @Nullable AutoTrack playingAuto() {
        AutoTrack track = auto;
        return track != null && track.trackId().equals(playing()) ? track : null;
    }

    LibraryState withAdjustments(Map<Place, PlaceAdjustment> adjustments) {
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
                stats,
                auto,
                adjustments);
    }
}
