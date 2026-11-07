package io.github.joaccog.spoticraft.common.ui;

/**
 * How the player last left the screen's layout, so the screen opens the same way next time in the same game. Used
 * only on the render thread.
 */
final class PlayerView {
    private boolean upNextOpen;

    /** Whether Up next shows beside the track list. */
    boolean upNextOpen() {
        return upNextOpen;
    }

    void setUpNextOpen(boolean open) {
        upNextOpen = open;
    }
}
