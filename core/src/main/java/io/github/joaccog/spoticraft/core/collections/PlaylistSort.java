package io.github.joaccog.spoticraft.core.collections;

/** How the listener's playlists are listed. */
public enum PlaylistSort {
    /** The newest first. */
    RECENT,
    /** By name, from A to Z. */
    NAME,
    /** In the order the listener set by hand. */
    CUSTOM;

    /** The sort after this one, back to the first after the last. */
    public PlaylistSort next() {
        return switch (this) {
            case RECENT -> NAME;
            case NAME -> CUSTOM;
            case CUSTOM -> RECENT;
        };
    }
}
