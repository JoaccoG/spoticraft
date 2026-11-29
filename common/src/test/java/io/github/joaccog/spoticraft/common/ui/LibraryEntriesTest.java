package io.github.joaccog.spoticraft.common.ui;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.common.ui.LibraryEntries.Entry;
import io.github.joaccog.spoticraft.core.catalog.Album;
import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.catalog.Composer;
import io.github.joaccog.spoticraft.core.catalog.Track;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

class LibraryEntriesTest {
    private static final Composer C418 = new Composer("c418", "C418");
    private static final Composer RAINE = new Composer("lena-raine", "Lena Raine");
    private static final Album ALPHA = new Album("volume-alpha", "Volume Alpha", 2011);
    private static final Album NETHER = new Album("nether-update", "Nether Update", 2020);

    private final LibraryState state = LibraryState.EMPTY.withAlbums(AlbumGroup.of(List.of(
            track("minecraft:music/game/sweden", "Sweden", ALPHA, C418),
            track("minecraft:records/pigstep", "Pigstep", NETHER, RAINE),
            track("minecraft:music/game/nether/chrysopoeia", "Chrysopoeia", NETHER, RAINE),
            track("othermod:music/storm", "Storm", null, C418))));

    @Test
    void listsTheAlbumsInReleaseOrderAndOpensEach() {
        List<Entry> albums = LibraryEntries.albums(state, "");

        assertThat(albums).extracting(Entry::title).containsExactly("Volume Alpha", "Nether Update");
        assertThat(albums.getLast().target()).isEqualTo(new TrackCollection.OfAlbum("nether-update"));
        assertThat(albums.getLast().tracks()).hasSize(2);
        assertThat(albums.getLast().detail()).startsWith("2020 · Lena Raine · ");
    }

    @Test
    void findsAnAlbumByItsComposer() {
        assertThat(LibraryEntries.albums(state, "  lena  "))
                .extracting(Entry::title)
                .containsExactly("Nether Update");
        assertThat(LibraryEntries.albums(state, "volume c418"))
                .extracting(Entry::title)
                .containsExactly("Volume Alpha");
        assertThat(LibraryEntries.albums(state, "volume raine")).isEmpty();
    }

    @Test
    void listsTheComposersByNameAndOpensEach() {
        List<Entry> composers = LibraryEntries.composers(state, "");

        assertThat(composers).extracting(Entry::title).containsExactly("C418", "Lena Raine");
        assertThat(composers.getFirst().target()).isEqualTo(new TrackCollection.OfComposer("c418"));
        assertThat(composers.getFirst().tracks()).isEmpty();
        assertThat(LibraryEntries.composers(state, "rai"))
                .extracting(Entry::title)
                .containsExactly("Lena Raine");
    }

    @Test
    void listsThePlaylistsAndOpensEach() {
        assertThat(LibraryEntries.playlists(state, "")).isEmpty();
    }

    private static Track track(String id, String title, @Nullable Album album, Composer composer) {
        return new Track(id, title, "minecraft", album, List.of(composer), List.of(), null, List.of(), null);
    }
}
