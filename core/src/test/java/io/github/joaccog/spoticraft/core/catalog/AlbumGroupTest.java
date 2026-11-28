package io.github.joaccog.spoticraft.core.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

class AlbumGroupTest {
    private static final Album ALPHA = new Album("volume-alpha", "Volume Alpha", 2011);
    private static final Album BETA = new Album("volume-beta", "Volume Beta", 2013);
    private static final Album AXOLOTL = new Album("axolotl", "Axolotl", 2013);

    @Test
    void listsAlbumsByYearAndTitleAndTheirTracksByTitle() {
        List<AlbumGroup> groups = AlbumGroup.of(List.of(
                track("minecraft:music/game/creative/aria_math", "Aria Math", BETA),
                track("minecraft:music/game/sweden", "Sweden", ALPHA),
                track("minecraft:music/game/water/axolotl", "Axolotl", AXOLOTL),
                track("minecraft:music/game/key", "key", ALPHA),
                track("minecraft:music/game/danny", "Danny", ALPHA)));

        assertThat(groups).extracting(AlbumGroup::album).containsExactly(ALPHA, AXOLOTL, BETA);
        assertThat(groups.getFirst().tracks()).extracting(Track::title).containsExactly("Danny", "key", "Sweden");
    }

    @Test
    void listsTheNumberedTracksOfAnAlbumByNumberBeforeTheRest() {
        Album mixtape = new Album("import:mixtape", "Mixtape", 2020);

        List<AlbumGroup> groups = AlbumGroup.of(List.of(
                numbered("import:sha256/a", "Alpha", mixtape, null),
                numbered("import:sha256/b", "Bravo", mixtape, 2),
                numbered("import:sha256/c", "Charlie", mixtape, 1)));

        assertThat(groups.getFirst().tracks()).extracting(Track::title).containsExactly("Charlie", "Bravo", "Alpha");
    }

    @Test
    void putsTheAlbumsOfUnknownYearAfterTheOthers() {
        Album mixtape = new Album("import:mixtape", "Mixtape", null);

        List<AlbumGroup> groups = AlbumGroup.of(List.of(
                track("import:sha256/ab", "Song", mixtape), track("minecraft:music/game/sweden", "Sweden", ALPHA)));

        assertThat(groups).extracting(AlbumGroup::album).containsExactly(ALPHA, mixtape);
    }

    @Test
    void putsTheTracksWithoutAnAlbumLast() {
        List<AlbumGroup> groups = AlbumGroup.of(List.of(
                track("othermod:music/storm", "Storm", null), track("minecraft:music/game/sweden", "Sweden", ALPHA)));

        assertThat(groups).extracting(AlbumGroup::album).containsExactly(ALPHA, null);
        assertThat(groups.getLast().tracks()).extracting(Track::title).containsExactly("Storm");
    }

    @Test
    void groupsNothingWhenThereAreNoTracks() {
        assertThat(AlbumGroup.of(List.of())).isEmpty();
    }

    private static Track numbered(String id, String title, Album album, @Nullable Integer number) {
        return new Track(id, title, "import", album, List.of(), List.of(), null, List.of(), number);
    }

    private static Track track(String id, String title, @Nullable Album album) {
        return new Track(id, title, "minecraft", album, List.of(), List.of(), null, List.of(), null);
    }
}
