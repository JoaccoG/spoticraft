package io.github.joaccog.spoticraft.core.playback;

import io.github.joaccog.spoticraft.core.catalog.Track;

/** Where processed audio becomes sound: the game's sound engine (ADR-0006). Its methods may be called from any thread. */
public interface AudioOutput {
    /** Starts playing a stream, in place of the one playing before. */
    void start(Track track, PlaybackStream stream);

    /** Stops the stream that is playing, if any. */
    void stop();
}
