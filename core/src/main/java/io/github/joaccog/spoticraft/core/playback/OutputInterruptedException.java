package io.github.joaccog.spoticraft.core.playback;

/**
 * The sound engine let go of a track before it played out, as the game does with every sound when it changes worlds
 * or reloads its sounds. The track itself is fine and can carry on.
 */
public final class OutputInterruptedException extends Exception {
    private static final long serialVersionUID = 1L;

    public OutputInterruptedException() {
        super("The sound engine stopped the track before its end");
    }
}
