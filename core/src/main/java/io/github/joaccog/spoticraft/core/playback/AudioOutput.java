package io.github.joaccog.spoticraft.core.playback;

import io.github.joaccog.spoticraft.core.catalog.Track;
import java.util.concurrent.CompletableFuture;

/** Where processed audio becomes sound: the game's sound engine (ADR-0006). Its methods may be called from any thread. */
public interface AudioOutput {
    /**
     * Starts playing a stream, in place of the one playing before.
     *
     * @return completes once the stream has played out, which can be a few seconds after its last sample was read,
     *     and completes exceptionally when it could not play to its end: with an {@link OutputInterruptedException}
     *     when the sound engine let go of a stream it had not read to its end
     */
    CompletableFuture<Void> start(Track track, PlaybackStream stream);

    /** Stops the stream that is playing, if any. */
    void stop();
}
