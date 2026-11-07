package io.github.joaccog.spoticraft.common.ui;

/**
 * Where the parts of the player go on a screen of a given size in GUI pixels: a sidebar on the left, the main panel
 * beside it, Up next on the right while it is open, and the playback bar across the bottom. The side panels grow with
 * the screen within limits.
 *
 * @param sidebar the navigation and the mixes
 * @param main the search box and the track list
 * @param upNext what plays next, with no width while it is closed
 * @param bar the playing track and the playback controls
 */
record PlayerLayout(Box sidebar, Box main, Box upNext, Box bar) {
    static final int MARGIN = 6;
    static final int GAP = 6;
    static final int BAR_HEIGHT = 36;
    static final int SIDEBAR_MIN = 100;
    static final int SIDEBAR_MAX = 150;
    static final int UP_NEXT_MIN = 120;
    static final int UP_NEXT_MAX = 180;

    /** The player with Up next closed. */
    static PlayerLayout of(int width, int height) {
        return of(width, height, false);
    }

    static PlayerLayout of(int width, int height, boolean upNextOpen) {
        int sidebarWidth = Math.clamp(width / 6, SIDEBAR_MIN, SIDEBAR_MAX);
        int top = MARGIN;
        int barY = height - MARGIN - BAR_HEIGHT;
        int panelHeight = Math.max(0, barY - GAP - top);
        Box sidebar = new Box(MARGIN, top, sidebarWidth, panelHeight);
        int mainX = sidebar.right() + GAP;
        int right = width - MARGIN;
        Box upNext = new Box(right, top, 0, panelHeight);
        if (upNextOpen) {
            int upNextWidth = Math.clamp(width / 5, UP_NEXT_MIN, UP_NEXT_MAX);
            upNext = new Box(right - upNextWidth, top, upNextWidth, panelHeight);
            right = upNext.x() - GAP;
        }
        Box main = new Box(mainX, top, Math.max(0, right - mainX), panelHeight);
        Box bar = new Box(MARGIN, barY, Math.max(0, width - 2 * MARGIN), BAR_HEIGHT);
        return new PlayerLayout(sidebar, main, upNext, bar);
    }
}
