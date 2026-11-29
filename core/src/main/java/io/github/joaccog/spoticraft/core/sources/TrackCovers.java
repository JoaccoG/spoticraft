package io.github.joaccog.spoticraft.core.sources;

import java.io.IOException;
import java.util.Optional;

/** Finds the cover of a track, such as the picture inside an imported file. */
public interface TrackCovers {
    /**
     * The encoded picture of a track's cover, such as a PNG or a JPEG.
     *
     * @return empty when the track has no cover
     * @throws IOException when the cover cannot be read
     */
    Optional<byte[]> cover(String trackId) throws IOException;
}
