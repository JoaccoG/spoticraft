package io.github.joaccog.spoticraft.common.ui;

/** Opens the menu of a track where the player right-clicked it. */
@FunctionalInterface
interface TrackMenuOpener {
    void open(String trackId, double mouseX, double mouseY);
}
