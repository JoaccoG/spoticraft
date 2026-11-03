package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * What the library screen shows, as one immutable snapshot (ADR-0005). The screen draws whichever snapshot is current
 * and never changes it.
 *
 * @param albums every track, grouped by album
 * @param playing the ID of the track that is playing, or null when nothing plays
 */
public record LibraryState(
        List<AlbumGroup> albums, @Nullable String playing) {
    public static final LibraryState EMPTY = new LibraryState(List.of(), null);

    public LibraryState {
        albums = List.copyOf(albums);
    }

    LibraryState withAlbums(List<AlbumGroup> albums) {
        return new LibraryState(albums, playing);
    }

    LibraryState withPlaying(@Nullable String playing) {
        return new LibraryState(albums, playing);
    }
}
