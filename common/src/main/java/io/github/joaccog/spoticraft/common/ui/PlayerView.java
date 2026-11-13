package io.github.joaccog.spoticraft.common.ui;

import org.jspecify.annotations.Nullable;

/**
 * How the player last left the screen: the page they looked at and its layout, so the screen opens the same way next
 * time in the same game. Used only on the render thread.
 */
final class PlayerView {
    private boolean upNextOpen;
    private @Nullable TrackCollection collection;

    /** The collection the main panel shows, or null while it shows the library. */
    @Nullable
    TrackCollection collection() {
        return collection;
    }

    /** The ID of the playlist the main panel shows, or null while it shows something else. */
    @Nullable
    String playlistId() {
        return collection instanceof TrackCollection.OfPlaylist playlist ? playlist.playlistId() : null;
    }

    /** Shows a collection in the main panel, or the library for null. */
    void open(@Nullable TrackCollection collection) {
        this.collection = collection;
    }

    /** Whether Up next shows beside the track list. */
    boolean upNextOpen() {
        return upNextOpen;
    }

    void setUpNextOpen(boolean open) {
        upNextOpen = open;
    }
}
