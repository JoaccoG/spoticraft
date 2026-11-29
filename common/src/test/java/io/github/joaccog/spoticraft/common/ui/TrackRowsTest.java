package io.github.joaccog.spoticraft.common.ui;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.common.ui.TrackRows.AlbumRow;
import io.github.joaccog.spoticraft.common.ui.TrackRows.Row;
import io.github.joaccog.spoticraft.common.ui.TrackRows.TrackRow;
import io.github.joaccog.spoticraft.core.catalog.Album;
import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.catalog.Composer;
import io.github.joaccog.spoticraft.core.catalog.Tag;
import io.github.joaccog.spoticraft.core.catalog.TagKind;
import io.github.joaccog.spoticraft.core.catalog.Track;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

class TrackRowsTest {
    private static final Album ALPHA = new Album("volume-alpha", "Volume Alpha", 2011);
    private static final Album NETHER = new Album("nether-update", "Nether Update", 2020);
    private static final Composer C418 = new Composer("c418", "C418");
    private static final Composer LENA = new Composer("lena-raine", "Lena Raine");
    private static final Tag CALM = new Tag("calm", TagKind.MOOD, "Calm", "Quiet");
    private static final Tag FAVORITES = new Tag("community-favorites", TagKind.COLLECTION, "Favorites", "Loved");

    private static final Track SWEDEN = track("minecraft:music/game/sweden", "Sweden", ALPHA, C418, CALM);

    private final LibraryState state = LibraryState.EMPTY
            .withAlbums(AlbumGroup.of(List.of(
                    SWEDEN,
                    track("minecraft:music/game/key", "Key", ALPHA, C418, CALM),
                    track("minecraft:records/pigstep", "Pigstep", NETHER, LENA, FAVORITES),
                    track("othermod:music/storm", "Storm", null, null))))
            .withNowPlaying(SWEDEN, null);

    @Test
    void putsEachAlbumsTracksUnderItsHeader() {
        List<Row> rows = TrackRows.of(state, Set.of()).rows();

        assertThat(rows)
                .extracting(TrackRowsTest::describe)
                .containsExactly(
                        "album Volume Alpha 2011 C418 2",
                        "1 Key C418 [calm]",
                        "2 Sweden C418 [calm] playing",
                        "album Nether Update 2020 Lena Raine 1",
                        "1 Pigstep Lena Raine []",
                        "album null null  1",
                        "1 Storm  []");
    }

    @Test
    void listsEveryTrackByTitleWhenFlat() {
        List<Row> rows = TrackRows.flat(state).rows();

        assertThat(rows)
                .extracting(TrackRowsTest::describe)
                .containsExactly(
                        "1 Key C418 [calm]", "2 Pigstep Lena Raine []", "3 Storm  []", "4 Sweden C418 [calm] playing");
        assertThat(rows).extracting(Row::top).containsExactly(0, 14, 28, 42);
    }

    @Test
    void stacksTheRowsByTheirHeights() {
        TrackRows rows = TrackRows.of(state, Set.of());

        assertThat(rows.rows()).extracting(Row::top).containsExactly(0, 24, 38, 52, 76, 90, 114);
        assertThat(rows.height()).isEqualTo(128);
    }

    @Test
    void hidesTheTracksOfACollapsedAlbum() {
        List<Row> rows =
                TrackRows.of(state, Set.of("volume-alpha", TrackRows.NO_ALBUM)).rows();

        assertThat(rows)
                .extracting(TrackRowsTest::describe)
                .containsExactly(
                        "album Volume Alpha 2011 C418 2 closed",
                        "album Nether Update 2020 Lena Raine 1",
                        "1 Pigstep Lena Raine []",
                        "album null null  1 closed");
    }

    @Test
    void findsTheRowsInViewWithoutLookingAtTheOthers() {
        List<Track> many = new ArrayList<>();
        for (int i = 0; i < 10_000; i++) {
            many.add(track("othermod:music/track_" + i, "Track " + i, ALPHA, C418));
        }
        TrackRows rows = TrackRows.of(LibraryState.EMPTY.withAlbums(AlbumGroup.of(many)), Set.of());

        List<Row> visible = rows.between(14 * 5000, 14 * 5000 + 200);

        assertThat(visible).hasSize(15).first().extracting(Row::top).isEqualTo(24 + 14 * 4998);
        assertThat(rows.height()).isEqualTo(24 + 14 * 10_000);
        assertThat(rows.at(30)).isInstanceOf(TrackRow.class);
        assertThat(rows.at(rows.height())).isNull();
    }

    private static String describe(Row row) {
        return switch (row) {
            case AlbumRow album ->
                "album " + album.title() + " " + album.year() + " " + album.composers() + " " + album.trackCount()
                        + (album.open() ? "" : " closed");
            case TrackRow track ->
                track.number() + " " + track.title() + " " + track.composers() + " " + track.moods()
                        + (track.playing() ? " playing" : "");
        };
    }

    private static Track track(
            String id, String title, @Nullable Album album, @Nullable Composer composer, Tag... tags) {
        return new Track(
                id,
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
