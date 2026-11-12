package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.core.collections.TrackListStore;
import io.github.joaccog.spoticraft.infra.collections.TrackListFile;
import java.io.IOException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Keeps a list of tracks, such as the liked tracks, in its file in the library. A file that cannot be read or written
 * is logged and left as it is, so the listener's own edits are never lost, and the game goes on without the list.
 */
final class LibraryTrackList implements TrackListStore {
    private static final Logger LOGGER = LoggerFactory.getLogger(LibraryTrackList.class);

    private final TrackListFile file;

    LibraryTrackList(TrackListFile file) {
        this.file = file;
    }

    @Override
    public List<String> load() {
        try {
            return file.load().orElse(List.of());
        } catch (IOException e) {
            LOGGER.warn("Could not read {}, so it starts empty: {}", file.name(), e.getMessage());
            return List.of();
        }
    }

    @Override
    public void save(List<String> trackIds) {
        try {
            file.save(trackIds);
        } catch (IOException e) {
            LOGGER.warn("Could not save {}: {}", file.name(), e.getMessage());
        }
    }
}
