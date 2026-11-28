package io.github.joaccog.spoticraft.core.sources;

import java.nio.file.Path;
import java.util.List;

/**
 * Brings the player's own music into the library and takes it out again. Importing copies the music, so the
 * player's files stay where they are. Both run in the background and the catalog shows their result when it is done.
 */
public interface MusicImporter {
    /** Copies music into the library: files, and the music files of folders and the folders inside them. */
    void importFiles(List<Path> paths);

    /** Deletes the library's copy of an imported track. */
    void remove(String trackId);
}
