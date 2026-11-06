package io.github.joaccog.spoticraft.core.playback;

/** What the player does once it reaches the end of a track or of the list it plays. */
public enum Repeat {
    /** It stops after the last track of the list. */
    OFF,
    /** It starts the list over after its last track. */
    ALL,
    /** It plays the same track again. */
    ONE;

    /** The mode after this one, in the order the repeat button goes through them. */
    public Repeat next() {
        return switch (this) {
            case OFF -> ALL;
            case ALL -> ONE;
            case ONE -> OFF;
        };
    }
}
