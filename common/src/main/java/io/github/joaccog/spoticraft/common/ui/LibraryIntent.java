package io.github.joaccog.spoticraft.common.ui;

import java.time.Duration;
import java.util.List;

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
}
