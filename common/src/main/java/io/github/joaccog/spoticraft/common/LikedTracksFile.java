package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.infra.collections.TrackListFile;
import io.github.joaccog.spoticraft.infra.storage.DataDirectory;
import jakarta.inject.Inject;

/** Keeps the liked tracks in {@code liked.json} in the library. */
final class LikedTracksFile extends LibraryTrackList {
    @Inject
    LikedTracksFile(DataDirectory library) {
        super(new TrackListFile(library, "liked.json"));
    }
}
