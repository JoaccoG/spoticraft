package io.github.joaccog.spoticraft.common.ui;

import org.jspecify.annotations.Nullable;

/**
 * How the player last left the screen: the page they looked at and its layout, so the screen opens the same way next
 * time in the same game. Used only on the render thread.
 */
final class PlayerView {
    private boolean upNextOpen;
    private @Nullable TrackCollection collection;
    private Page page = Page.LIBRARY;

    /** The collection the main panel shows, or null while it shows another page. */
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
        page = Page.LIBRARY;
    }

    /** Whether the main panel shows the listening statistics. */
    boolean stats() {
        return page == Page.STATS;
    }

    /** Shows the listening statistics in the main panel. */
    void openStats() {
        collection = null;
        page = Page.STATS;
    }

    /** Whether the main panel shows where the game plays its music. */
    boolean gameMusic() {
        return page == Page.GAME_MUSIC;
    }

    /** Shows where the game plays its music in the main panel. */
    void openGameMusic() {
        collection = null;
        page = Page.GAME_MUSIC;
    }

    /** Whether the main panel shows the library. */
    boolean library() {
        return collection == null && page == Page.LIBRARY;
    }

    /** Whether Up next shows beside the track list. */
    boolean upNextOpen() {
        return upNextOpen;
    }

    void setUpNextOpen(boolean open) {
        upNextOpen = open;
    }

    /** The pages of the main panel that are not a collection. */
    private enum Page {
        LIBRARY,
        STATS,
        GAME_MUSIC
    }
}
