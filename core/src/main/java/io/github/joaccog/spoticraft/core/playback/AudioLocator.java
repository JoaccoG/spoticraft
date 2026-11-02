package io.github.joaccog.spoticraft.core.playback;

import java.io.IOException;
import java.util.Optional;

/** Finds the encoded audio of tracks, such as the game's sound files or imported files. */
public interface AudioLocator {
    /** The audio of a track, or empty when this locator does not have it. */
    Optional<AudioFile> open(String trackId) throws IOException;
}
