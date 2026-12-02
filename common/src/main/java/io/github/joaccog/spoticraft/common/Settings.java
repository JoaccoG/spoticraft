package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.core.playback.PlayModes;

/**
 * What the player sets in {@code config/spoticraft.json}.
 *
 * @param library where the player's library lives
 * @param playModes how the player goes through a list of tracks
 * @param playback how a track behaves around the game
 */
public record Settings(Library library, PlayModes playModes, Playback playback) {
    public static Settings defaults() {
        return new Settings(Library.GLOBAL, PlayModes.DEFAULT, Playback.DEFAULT);
    }

    public Settings withPlayModes(PlayModes modes) {
        return new Settings(library, modes, playback);
    }

    public Settings withLibrary(Library library) {
        return new Settings(library, playModes, playback);
    }

    public Settings withPlayback(Playback playback) {
        return new Settings(library, playModes, playback);
    }

    /**
     * How a track behaves around the game.
     *
     * @param pauseWithGame whether the track pauses while the game pauses
     * @param keepAfterWorld whether the track goes on in the title screen once the player leaves a world
     * @param subtitles whether the playing track shows among the game's subtitles
     * @param resume whether the game starts with the track and the queue the last one left, waiting to carry on
     */
    public record Playback(boolean pauseWithGame, boolean keepAfterWorld, boolean subtitles, boolean resume) {
        public static final Playback DEFAULT = new Playback(true, true, true, true);

        public Playback withPauseWithGame(boolean on) {
            return new Playback(on, keepAfterWorld, subtitles, resume);
        }

        public Playback withKeepAfterWorld(boolean on) {
            return new Playback(pauseWithGame, on, subtitles, resume);
        }

        public Playback withSubtitles(boolean on) {
            return new Playback(pauseWithGame, keepAfterWorld, on, resume);
        }

        public Playback withResume(boolean on) {
            return new Playback(pauseWithGame, keepAfterWorld, subtitles, on);
        }
    }

    /** Where the player's library lives (ADR-0007). */
    public enum Library {
        /** In the operating system's data folder, shared by every launcher instance. */
        GLOBAL,
        /** In this instance's folder, apart from every other instance. */
        INSTANCE
    }
}
