package io.github.joaccog.spoticraft.common.ui;

import org.jspecify.annotations.Nullable;

/**
 * How the player last left the screen: the page they looked at and its layout, so the screen opens the same way next
 * time in the same game. Used only on the render thread.
 */
final class PlayerView {
    private boolean upNextOpen;
    private @Nullable String playlistId;

    /** The ID of the playlist the main panel shows, or null while it shows the library. */
    @Nullable
    String playlistId() {
        return playlistId;
    }

    /** Shows a playlist in the main panel, or the library for null. */
    void open(@Nullable String playlistId) {
        this.playlistId = playlistId;
    }

    /** Whether Up next shows beside the track list. */
    boolean upNextOpen() {
        return upNextOpen;
    }

    void setUpNextOpen(boolean open) {
        upNextOpen = open;
    }
}
