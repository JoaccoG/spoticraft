package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.core.playback.PlayModes;

/**
 * What the player sets in {@code config/spoticraft.json}.
 *
 * @param library where the player's library lives
 * @param playModes how the player goes through a list of tracks
 */
public record Settings(Library library, PlayModes playModes) {
    public static Settings defaults() {
        return new Settings(Library.GLOBAL, PlayModes.DEFAULT);
    }

    public Settings withPlayModes(PlayModes modes) {
        return new Settings(library, modes);
    }

    public Settings withLibrary(Library library) {
        return new Settings(library, playModes);
    }

    /** Where the player's library lives (ADR-0007). */
    public enum Library {
        /** In the operating system's data folder, shared by every launcher instance. */
        GLOBAL,
        /** In this instance's folder, apart from every other instance. */
        INSTANCE
    }
}
