package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.infra.collections.TrackListFile;
import io.github.joaccog.spoticraft.infra.storage.DataDirectory;
import jakarta.inject.Inject;

/** Keeps the never-play list in {@code never-play.json} in the library. */
final class NeverPlayFile extends LibraryTrackList {
    @Inject
    NeverPlayFile(DataDirectory library) {
        super(new TrackListFile(library, "never-play.json"));
    }
}
