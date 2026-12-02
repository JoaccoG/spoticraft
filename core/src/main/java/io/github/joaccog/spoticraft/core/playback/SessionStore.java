package io.github.joaccog.spoticraft.core.playback;

import java.io.IOException;
import java.util.Optional;

/** Keeps where the listener left off for the next game. */
public interface SessionStore {
    /**
     * Where the listener left off last time.
     *
     * @return empty when nothing was kept
     */
    Optional<Session> load() throws IOException;

    /** Keeps where the listener is now, or forgets it for none. */
    void save(Optional<Session> session) throws IOException;
}
