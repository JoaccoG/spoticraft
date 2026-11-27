package io.github.joaccog.spoticraft.common.ui;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.core.catalog.Album;
import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.catalog.Composer;
import io.github.joaccog.spoticraft.core.catalog.Tag;
import io.github.joaccog.spoticraft.core.catalog.TagKind;
import io.github.joaccog.spoticraft.core.catalog.Track;
import java.util.List;
import java.util.Locale;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SearchFilterTest {
    private static final Album ALPHA = new Album("volume-alpha", "Volume Alpha", 2011);
    private static final Album NETHER = new Album("nether-update", "Nether Update", 2020);
    private static final Composer C418 = new Composer("c418", "C418");
    private static final Composer LENA = new Composer("lena-raine", "Lena Raine");
    private static final Tag CALM = new Tag("calm", TagKind.MOOD, "Calm", "Quiet");
    private static final Tag EERIE = new Tag("eerie", TagKind.MOOD, "Eerie", "Dark");
    private static final Tag FAVORITES = new Tag("community-favorites", TagKind.COLLECTION, "Favorites", "Loved");

    private final List<AlbumGroup> library = AlbumGroup.of(List.of(
            track("Sweden", ALPHA, C418, CALM),
            track("Key", ALPHA, C418, EERIE),
            track("Pigstep", NETHER, LENA, EERIE, FAVORITES),
            track("Storm", null, null)));

    @ParameterizedTest
    @CsvSource({
        "sweden, Sweden",
        "SWE, Sweden",
        "lena, Pigstep",
        "nether, Pigstep",
        "eerie, Key Pigstep",
        "eerie c418, Key",
        "'  alpha   calm ', Sweden",
        "storm, Storm"
    })
    void keepsTheTracksThatContainEveryWord(String query, String titles) {
        List<String> found = SearchFilter.apply(library, query).stream()
                .flatMap(group -> group.tracks().stream())
                .map(Track::title)
                .toList();

        assertThat(found).containsExactly(titles.split(" "));
    }

    @Test
    void leavesOutTheAlbumsWithNoMatch() {
        assertThat(SearchFilter.apply(library, "pigstep"))
                .extracting(AlbumGroup::album)
                .containsExactly(NETHER);
    }

    @Test
    void doesNotSearchCollections() {
        assertThat(SearchFilter.apply(library, "favorites")).isEmpty();
    }

    @Test
    void keepsEverythingForAnEmptyQuery() {
        assertThat(SearchFilter.apply(library, "   ")).isSameAs(library);
    }

    private static Track track(String title, @Nullable Album album, @Nullable Composer composer, Tag... tags) {
        return new Track(
                "minecraft:" + title.toLowerCase(Locale.ROOT),
                title,
                "minecraft",
                album,
                composer == null ? List.of() : List.of(composer),
                List.of(tags),
                null,
                List.of(),
                null);
    }
}
