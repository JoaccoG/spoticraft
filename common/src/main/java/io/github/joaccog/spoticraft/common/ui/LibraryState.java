package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.catalog.Track;
import io.github.joaccog.spoticraft.core.playback.PlayModes;
import io.github.joaccog.spoticraft.core.playback.PlaybackProgress;
import io.github.joaccog.spoticraft.core.playback.UpNext;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * What the library screen shows, as one immutable snapshot (ADR-0005). The screen draws whichever snapshot is current
 * and never changes it.
 *
 * @param albums every track, grouped by album
 * @param nowPlaying the track that is playing or paused, or null when there is none
 * @param progress where the player stands in that track, or null until it knows
 * @param modes how the player goes through the list it plays
 * @param upNext what plays after the current track
 */
public record LibraryState(
        List<AlbumGroup> albums,
        @Nullable Track nowPlaying,
        @Nullable PlaybackProgress progress,
        PlayModes modes,
        UpNext upNext) {
    public static final LibraryState EMPTY = new LibraryState(List.of(), null, null, PlayModes.DEFAULT, UpNext.EMPTY);

    public LibraryState {
        albums = List.copyOf(albums);
    }

    /** The ID of the track that is playing or paused, or null when there is none. */
    public @Nullable String playing() {
        return nowPlaying == null ? null : nowPlaying.id();
    }

    /** Whether the listener paused the track. */
    public boolean paused() {
        return progress != null && progress.paused();
    }

    LibraryState withAlbums(List<AlbumGroup> albums) {
        return new LibraryState(albums, nowPlaying, progress, modes, upNext);
    }

    LibraryState withNowPlaying(@Nullable Track nowPlaying, @Nullable PlaybackProgress progress) {
        return new LibraryState(albums, nowPlaying, progress, modes, upNext);
    }

    LibraryState withProgress(@Nullable PlaybackProgress progress) {
        return new LibraryState(albums, nowPlaying, progress, modes, upNext);
    }

    LibraryState withModes(PlayModes modes) {
        return new LibraryState(albums, nowPlaying, progress, modes, upNext);
    }

    LibraryState withUpNext(UpNext upNext) {
        return new LibraryState(albums, nowPlaying, progress, modes, upNext);
    }
}
