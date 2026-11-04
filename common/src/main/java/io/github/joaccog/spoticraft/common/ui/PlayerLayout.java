package io.github.joaccog.spoticraft.common.ui;

/**
 * Where the parts of the player go on a screen of a given size in GUI pixels: a sidebar on the left, the main panel
 * beside it, and the playback bar across the bottom. The sidebar grows with the screen within limits.
 *
 * @param sidebar the navigation and the mixes
 * @param main the search box and the track list
 * @param bar the playing track and the playback controls
 */
record PlayerLayout(Box sidebar, Box main, Box bar) {
    static final int MARGIN = 6;
    static final int GAP = 6;
    static final int BAR_HEIGHT = 36;
    static final int SIDEBAR_MIN = 100;
    static final int SIDEBAR_MAX = 150;

    static PlayerLayout of(int width, int height) {
        int sidebarWidth = Math.clamp(width / 6, SIDEBAR_MIN, SIDEBAR_MAX);
        int top = MARGIN;
        int barY = height - MARGIN - BAR_HEIGHT;
        int panelHeight = Math.max(0, barY - GAP - top);
        Box sidebar = new Box(MARGIN, top, sidebarWidth, panelHeight);
        int mainX = sidebar.right() + GAP;
        Box main = new Box(mainX, top, Math.max(0, width - MARGIN - mainX), panelHeight);
        Box bar = new Box(MARGIN, barY, Math.max(0, width - 2 * MARGIN), BAR_HEIGHT);
        return new PlayerLayout(sidebar, main, bar);
    }
}
