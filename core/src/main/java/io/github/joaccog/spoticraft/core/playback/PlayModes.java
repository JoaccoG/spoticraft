package io.github.joaccog.spoticraft.core.playback;

/**
 * How the player goes through a list of tracks.
 *
 * @param shuffle whether it plays the list in a random order
 * @param repeat what it does at the end of a track or of the list
 */
public record PlayModes(boolean shuffle, Repeat repeat) {
    /** The list in order, played once. */
    public static final PlayModes DEFAULT = new PlayModes(false, Repeat.OFF);

    public PlayModes withShuffle(boolean on) {
        return new PlayModes(on, repeat);
    }

    public PlayModes withRepeat(Repeat mode) {
        return new PlayModes(shuffle, mode);
    }
}
