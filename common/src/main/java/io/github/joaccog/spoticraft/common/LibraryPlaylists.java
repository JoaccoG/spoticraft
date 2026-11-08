package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.core.collections.Playlist;
import io.github.joaccog.spoticraft.core.collections.PlaylistOrder;
import io.github.joaccog.spoticraft.core.collections.PlaylistStore;
import io.github.joaccog.spoticraft.infra.collections.PlaylistFiles;
import jakarta.inject.Inject;
import java.io.IOException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Keeps the playlists in the library's files. A file that cannot be read or written is logged and left as it is, so a
 * playlist the listener edited by hand is never lost, and the game goes on without it.
 */
final class LibraryPlaylists implements PlaylistStore {
    private static final Logger LOGGER = LoggerFactory.getLogger(LibraryPlaylists.class);

    private final PlaylistFiles files;

    @Inject
    LibraryPlaylists(PlaylistFiles files) {
        this.files = files;
    }

    @Override
    public List<Playlist> load() {
        try {
            return files.load((path, problem) -> LOGGER.warn(
                    "Could not read the playlist in {}, so it is left out: {}", path, problem.getMessage()));
        } catch (IOException e) {
            LOGGER.warn("Could not read the playlists: {}", e.getMessage());
            return List.of();
        }
    }

    @Override
    public void save(Playlist playlist) {
        try {
            files.save(playlist);
        } catch (IOException e) {
            LOGGER.warn("Could not save the playlist {}: {}", playlist.name(), e.getMessage());
        }
    }

    @Override
    public void delete(String id) {
        try {
            files.delete(id);
        } catch (IOException e) {
            LOGGER.warn("Could not delete the playlist {}: {}", id, e.getMessage());
        }
    }

    @Override
    public PlaylistOrder loadOrder() {
        try {
            return files.loadOrder().orElse(PlaylistOrder.DEFAULT);
        } catch (IOException e) {
            LOGGER.warn("Could not read how the playlists are sorted, so the newest show first: {}", e.getMessage());
            return PlaylistOrder.DEFAULT;
        }
    }

    @Override
    public void saveOrder(PlaylistOrder order) {
        try {
            files.saveOrder(order);
        } catch (IOException e) {
            LOGGER.warn("Could not save how the playlists are sorted: {}", e.getMessage());
        }
    }
}
