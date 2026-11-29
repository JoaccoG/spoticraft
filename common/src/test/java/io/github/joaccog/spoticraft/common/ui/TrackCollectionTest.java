package io.github.joaccog.spoticraft.common.ui;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.core.catalog.Album;
import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.catalog.Composer;
import io.github.joaccog.spoticraft.core.catalog.Tag;
import io.github.joaccog.spoticraft.core.catalog.TagKind;
import io.github.joaccog.spoticraft.core.catalog.Track;
import java.util.List;
import org.junit.jupiter.api.Test;

class TrackCollectionTest {
    private static final Tag FAVORITES =
            new Tag("community-favorites", TagKind.COLLECTION, "Community Favorites", "Loved");
    private static final Tag CLASSICS = new Tag("all-time-classics", TagKind.COLLECTION, "All Time Classics", "Old");

    @Test
    void listsTheTracksTheMixesTagPicks() {
        Track sweden = track("minecraft:music/game/sweden", CLASSICS);
        Track pigstep = track("minecraft:records/pigstep", FAVORITES);
        Track cat = track("minecraft:records/cat", CLASSICS, FAVORITES);
        Track boss = track("minecraft:music/game/boss");
        LibraryState library = LibraryState.EMPTY.withAlbums(AlbumGroup.of(List.of(sweden, pigstep, cat, boss)));

        assertThat(new TrackCollection.OfMix(Mix.COMMUNITY_FAVORITES).tracks(library))
                .containsExactlyInAnyOrder(pigstep.id(), cat.id());
        assertThat(new TrackCollection.OfMix(Mix.ALL_TIME_CLASSICS).tracks(library))
                .containsExactlyInAnyOrder(sweden.id(), cat.id());
        assertThat(new TrackCollection.OfMix(Mix.ALL_TIME_CLASSICS).reorderable())
                .isFalse();
        assertThat(new TrackCollection.OfMix(Mix.ALL_TIME_CLASSICS).removeLabel())
                .isNull();
    }

    @Test
    void listsTheImportedMusicOnItsOwnPage() {
        Track song = new Track("import:sha256/ab", "Song", "import", null, List.of(), List.of(), null, List.of(), null);
        Track cat = track("minecraft:records/cat");
        LibraryState library = LibraryState.EMPTY.withAlbums(AlbumGroup.of(List.of(song, cat)));

        TrackCollection yourMusic = new TrackCollection.YourMusic();

        assertThat(yourMusic.tracks(library)).containsExactly(song.id());
        assertThat(yourMusic.reorderable()).isFalse();
        assertThat(yourMusic.removeLabel()).isNull();
    }

    @Test
    void listsTheTracksOfAnAlbumInItsOrder() {
        Album alpha = new Album("volume-alpha", "Volume Alpha", 2011);
        Track sweden = new Track(
                "minecraft:music/game/sweden",
                "Sweden",
                "minecraft",
                alpha,
                List.of(),
                List.of(),
                null,
                List.of(),
                null);
        Track cat = new Track(
                "minecraft:records/cat", "Cat", "minecraft", alpha, List.of(), List.of(), null, List.of(), null);
        LibraryState library =
                LibraryState.EMPTY.withAlbums(AlbumGroup.of(List.of(sweden, cat, track("minecraft:records/11"))));

        TrackCollection album = new TrackCollection.OfAlbum("volume-alpha");

        assertThat(album.exists(library)).isTrue();
        assertThat(album.title(library).getString()).isEqualTo("Volume Alpha");
        assertThat(album.tracks(library)).containsExactly(cat.id(), sweden.id());
        assertThat(new TrackCollection.OfAlbum("gone").exists(library)).isFalse();
    }

    @Test
    void listsTheTracksOfAComposerAlbumAfterAlbum() {
        Composer c418 = new Composer("c418", "C418");
        Composer raine = new Composer("lena-raine", "Lena Raine");
        Album alpha = new Album("volume-alpha", "Volume Alpha", 2011);
        Album caves = new Album("caves-and-cliffs", "Caves & Cliffs", 2021);
        Track sweden = new Track(
                "minecraft:music/game/sweden",
                "Sweden",
                "minecraft",
                alpha,
                List.of(c418),
                List.of(),
                null,
                List.of(),
                null);
        Track pigstep = new Track(
                "minecraft:records/pigstep",
                "Pigstep",
                "minecraft",
                caves,
                List.of(raine),
                List.of(),
                null,
                List.of(),
                null);
        Track duet = new Track(
                "minecraft:music/game/duet",
                "Duet",
                "minecraft",
                caves,
                List.of(c418, raine),
                List.of(),
                null,
                List.of(),
                null);
        LibraryState library = LibraryState.EMPTY.withAlbums(AlbumGroup.of(List.of(sweden, pigstep, duet)));

        TrackCollection.OfComposer composer = new TrackCollection.OfComposer("c418");

        assertThat(composer.exists(library)).isTrue();
        assertThat(composer.title(library).getString()).isEqualTo("C418");
        assertThat(composer.tracks(library)).containsExactly(sweden.id(), duet.id());
        assertThat(composer.includes(pigstep)).isFalse();
        assertThat(new TrackCollection.OfComposer("nobody").exists(library)).isFalse();
    }

    private static Track track(String id, Tag... tags) {
        return new Track(id, id, "minecraft", null, List.of(), List.of(tags), null, List.of(), null);
    }
}
