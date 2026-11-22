package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.core.catalog.Place;
import io.github.joaccog.spoticraft.core.collections.PlaylistSort;
import io.github.joaccog.spoticraft.core.context.PlaylistUse;
import io.github.joaccog.spoticraft.core.insights.StatsPeriod;
import java.time.Duration;
import java.util.List;
import java.util.function.Consumer;

/** What the player asks for on the library screen (ADR-0005). The screen dispatches it and never acts on its own. */
public sealed interface LibraryIntent {
    /**
     * Play a track in place of the one playing, and go on through the list it was chosen from.
     *
     * @param list the IDs of the tracks listed where it was chosen, in the order they show
     */
    record PlayTrack(String trackId, List<String> list) implements LibraryIntent {
        public PlayTrack {
            list = List.copyOf(list);
        }
    }

    /** Stop the track that is playing. */
    record Stop() implements LibraryIntent {}

    /** Pause the track, or resume it when it is paused. */
    record TogglePause() implements LibraryIntent {}

    /** Play the next track of the list. */
    record Next() implements LibraryIntent {}

    /** Start the track over, or play the one before it in its first seconds. */
    record Previous() implements LibraryIntent {}

    /** Move the track to a position in it. */
    record Seek(Duration position) implements LibraryIntent {}

    /** Turn shuffle on or off. */
    record ToggleShuffle() implements LibraryIntent {}

    /** Go on to the next repeat mode: off, the whole list, one track. */
    record CycleRepeat() implements LibraryIntent {}

    /** Queue a track after the tracks already queued. */
    record AddToQueue(String trackId) implements LibraryIntent {}

    /** Queue a track to play right after the current one. */
    record PlayNext(String trackId) implements LibraryIntent {}

    /**
     * Take a track out of the queue.
     *
     * @param place where the track shows in the queue, from 0
     */
    record RemoveQueued(int place, String trackId) implements LibraryIntent {}

    /**
     * Move a queued track to another place in the queue.
     *
     * @param from where the track shows in the queue, from 0
     * @param to where it goes, as a place in the queue once it is out of the way
     */
    record MoveQueued(int from, int to, String trackId) implements LibraryIntent {}

    /**
     * Play a queued track now, dropping the ones queued before it.
     *
     * @param place where the track shows in the queue, from 0
     */
    record JumpToQueued(int place, String trackId) implements LibraryIntent {}

    /**
     * Play one of the list's tracks still to come now, skipping the ones before it.
     *
     * @param steps how far ahead the track shows: 1 for the list's next track
     */
    record JumpAhead(int steps, String trackId) implements LibraryIntent {}

    /**
     * Play the track at a place in a list, and go on through the list. It tells apart a track the list has twice.
     *
     * @param list the IDs of the list's tracks, in the order they show
     * @param place where the track shows in the list, from 0
     */
    record PlayFrom(List<String> list, int place) implements LibraryIntent {
        public PlayFrom {
            list = List.copyOf(list);
        }
    }

    /**
     * Play a whole list from its first track, or from any of them when shuffling.
     *
     * @param list the IDs of the list's tracks, in the order they show
     */
    record PlayAll(List<String> list) implements LibraryIntent {
        public PlayAll {
            list = List.copyOf(list);
        }
    }

    /**
     * Make a playlist.
     *
     * @param tracks the IDs of the tracks it starts with
     * @param created told the new playlist's ID, to open it
     */
    record CreatePlaylist(String name, List<String> tracks, Consumer<String> created) implements LibraryIntent {
        public CreatePlaylist {
            tracks = List.copyOf(tracks);
        }
    }

    /** Give a playlist another name. */
    record RenamePlaylist(String playlistId, String name) implements LibraryIntent {}

    /** Delete a playlist for good. */
    record DeletePlaylist(String playlistId) implements LibraryIntent {}

    /** Add a track after a playlist's last, even when the playlist has it already. */
    record AddToPlaylist(String playlistId, String trackId) implements LibraryIntent {}

    /**
     * Take a track out of a playlist.
     *
     * @param place where the track shows in the playlist, from 0
     */
    record RemoveFromPlaylist(String playlistId, int place, String trackId) implements LibraryIntent {}

    /**
     * Move a playlist's track to another place in it.
     *
     * @param from where the track shows in the playlist, from 0
     * @param to where it goes, as a place in the playlist once it is out of the way
     */
    record MovePlaylistTrack(String playlistId, int from, int to, String trackId) implements LibraryIntent {}

    /** List the playlists another way. */
    record SortPlaylists(PlaylistSort sort) implements LibraryIntent {}

    /**
     * Move a playlist to another place while they are sorted by hand.
     *
     * @param from where the playlist shows, from 0
     * @param to where it goes, as a place in the list once it is out of the way
     */
    record MovePlaylist(int from, int to, String playlistId) implements LibraryIntent {}

    /** Likes a track, or takes its like back when the listener likes it already. */
    static LibraryIntent toggleLike(LibraryState state, String trackId) {
        return state.likes(trackId) ? new Unlike(trackId) : new Like(trackId);
    }

    /** Like a track, first of the liked tracks. */
    record Like(String trackId) implements LibraryIntent {}

    /** Take a track's like back. */
    record Unlike(String trackId) implements LibraryIntent {}

    /**
     * Move a liked track to another place among them.
     *
     * @param from where the track shows among the liked tracks, from 0
     * @param to where it goes, as a place in the list once it is out of the way
     */
    record MoveLiked(int from, int to, String trackId) implements LibraryIntent {}

    /** Never play a track again, and leave it now if it plays. */
    record Block(String trackId) implements LibraryIntent {}

    /** Let a track play again. */
    record Allow(String trackId) implements LibraryIntent {}

    /** Show the listening statistics of a period. */
    record ShowStats(StatsPeriod period) implements LibraryIntent {}

    /** Have a place of the game play a playlist, along with its own tracks or in their place. */
    record UsePlaylistHere(Place place, String playlistId, PlaylistUse use) implements LibraryIntent {}

    /** Stop a place of the game playing its playlist. */
    record RemovePlaylistHere(Place place) implements LibraryIntent {}

    /** Stop a place of the game playing one of its own tracks. */
    record LeaveOut(Place place, String trackId) implements LibraryIntent {}

    /** Have a place of the game play again one of its own tracks it left out. */
    record BringBack(Place place, String trackId) implements LibraryIntent {}

    /** Take a place of the game back to vanilla. */
    record ResetPlace(Place place) implements LibraryIntent {}
}
