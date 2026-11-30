package io.github.joaccog.spoticraft.common.ui;

import org.jspecify.annotations.Nullable;

/**
 * How the player last left the screen: the page they looked at and its layout, so the screen opens the same way next
 * time in the same game. Used only on the render thread.
 */
final class PlayerView {
    private boolean upNextOpen;
    private @Nullable TrackCollection collection;
    private boolean stats;
    private boolean settings;
    private LibraryFilter filter = LibraryFilter.ALL;

    /** The collection the main panel shows, or null while it shows the library or the statistics. */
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
        stats = false;
        settings = false;
    }

    /** Whether the main panel shows the listening statistics. */
    boolean stats() {
        return stats;
    }

    /** Shows the listening statistics in the main panel. */
    void openStats() {
        collection = null;
        stats = true;
        settings = false;
    }

    /** Whether the main panel shows the settings. */
    boolean settings() {
        return settings;
    }

    /** Shows the settings in the main panel. */
    void openSettings() {
        collection = null;
        stats = false;
        settings = true;
    }

    /** Whether the main panel shows the library. */
    boolean library() {
        return collection == null && !stats && !settings;
    }

    /** What the library lists. */
    LibraryFilter filter() {
        return filter;
    }

    /** Shows the library listing what a chip picks. */
    void openLibrary(LibraryFilter filter) {
        this.filter = filter;
        open(null);
    }

    /** Whether Up next shows beside the track list. */
    boolean upNextOpen() {
        return upNextOpen;
    }

    void setUpNextOpen(boolean open) {
        upNextOpen = open;
    }
}
