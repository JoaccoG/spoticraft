package io.github.joaccog.spoticraft.common.ui;

/** Takes a track the player dropped somewhere on the screen, such as on a playlist in the sidebar. */
@FunctionalInterface
interface TrackDropper {
    void drop(String trackId, double mouseX, double mouseY);
}
