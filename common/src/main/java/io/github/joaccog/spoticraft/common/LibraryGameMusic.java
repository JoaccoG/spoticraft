package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.core.catalog.Place;
import io.github.joaccog.spoticraft.core.context.GameMusicStore;
import io.github.joaccog.spoticraft.core.context.PlaceAdjustment;
import io.github.joaccog.spoticraft.infra.context.GameMusicFile;
import io.github.joaccog.spoticraft.infra.storage.DataDirectory;
import jakarta.inject.Inject;
import java.io.IOException;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Keeps what the listener changed in the music of each place in {@code game_music.json} in the library. A file that
 * cannot be read or written is logged and left as it is, so the listener's own edits are never lost, and every place
 * plays as in vanilla meanwhile.
 */
final class LibraryGameMusic implements GameMusicStore {
    private static final Logger LOGGER = LoggerFactory.getLogger(LibraryGameMusic.class);

    private final GameMusicFile file;

    @Inject
    LibraryGameMusic(DataDirectory library) {
        this.file = new GameMusicFile(library);
    }

    @Override
    public Map<Place, PlaceAdjustment> load() {
        try {
            return file.load().orElse(Map.of());
        } catch (IOException e) {
            LOGGER.warn(
                    "Could not read {}, so every place plays as in vanilla: {}", GameMusicFile.NAME, e.getMessage());
            return Map.of();
        }
    }

    @Override
    public void save(Map<Place, PlaceAdjustment> adjustments) {
        try {
            file.save(adjustments);
        } catch (IOException e) {
            LOGGER.warn("Could not save {}: {}", GameMusicFile.NAME, e.getMessage());
        }
    }
}
