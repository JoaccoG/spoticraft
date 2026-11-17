package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.core.playback.Interruption;
import io.github.joaccog.spoticraft.core.playback.PlayModes;

/**
 * What the player sets in {@code config/spoticraft.json}.
 *
 * @param library where the player's library lives
 * @param playModes how the player goes through a list of tracks
 * @param situationInterrupts when a change of situation in the game cuts the music the player chose
 */
public record Settings(Library library, PlayModes playModes, Interruption situationInterrupts) {
    public static Settings defaults() {
        return new Settings(Library.GLOBAL, PlayModes.DEFAULT, Interruption.EXCEPTIONAL);
    }

    public Settings withPlayModes(PlayModes modes) {
        return new Settings(library, modes, situationInterrupts);
    }

    /** Where the player's library lives (ADR-0007). */
    public enum Library {
        /** In the operating system's data folder, shared by every launcher instance. */
        GLOBAL,
        /** In this instance's folder, apart from every other instance. */
        INSTANCE
    }
}
