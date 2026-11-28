package io.github.joaccog.spoticraft.common.ui;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.common.ui.UpNextRows.HeadingRow;
import io.github.joaccog.spoticraft.common.ui.UpNextRows.Row;
import io.github.joaccog.spoticraft.common.ui.UpNextRows.TrackRow;
import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.catalog.Composer;
import io.github.joaccog.spoticraft.core.catalog.Track;
import io.github.joaccog.spoticraft.core.playback.UpNext;
import java.util.List;
import org.junit.jupiter.api.Test;

class UpNextRowsTest {
    private static final Composer C418 = new Composer("c418", "C418");
    private static final Track SWEDEN = track("minecraft:music/game/sweden", "Sweden");
    private static final Track KEY = track("minecraft:music/game/key", "Key");
    private static final Track CAT = track("minecraft:records/cat", "Cat");

    private final LibraryState library = LibraryState.EMPTY.withAlbums(AlbumGroup.of(List.of(SWEDEN, KEY, CAT)));

    @Test
    void listsThePlayingTrackThenTheQueueThenTheList() {
        LibraryState state = library.withNowPlaying(SWEDEN, null)
                .withUpNext(new UpNext(List.of(CAT.id(), KEY.id()), List.of(KEY.id(), CAT.id())));

        assertThat(UpNextRows.of(state).rows())
                .extracting(UpNextRowsTest::describe)
                .containsExactly(
                        "NOW_PLAYING",
                        "NOW_PLAYING 0 Sweden C418",
                        "QUEUED",
                        "QUEUED 0 Cat C418",
                        "QUEUED 1 Key C418",
                        "LISTED",
                        "LISTED 1 Key C418",
                        "LISTED 2 Cat C418");
    }

    @Test
    void leavesEmptyPartsOut() {
        LibraryState state = library.withUpNext(new UpNext(List.of(), List.of(KEY.id())));

        assertThat(UpNextRows.of(state).rows())
                .extracting(UpNextRowsTest::describe)
                .containsExactly("LISTED", "LISTED 1 Key C418");
        assertThat(UpNextRows.of(LibraryState.EMPTY).rows()).isEmpty();
    }

    @Test
    void keepsThePlacesOfTheTracksAroundOneTheLibraryLost() {
        LibraryState state = library.withUpNext(
                new UpNext(List.of("othermod:music/gone", KEY.id()), List.of("othermod:music/gone")));

        assertThat(UpNextRows.of(state).rows())
                .extracting(UpNextRowsTest::describe)
                .containsExactly("QUEUED", "QUEUED 1 Key C418");
    }

    @Test
    void leavesOutTracksTheListenerNeverWantsToHear() {
        LibraryState state = library.withNeverPlay(List.of(CAT.id()))
                .withUpNext(new UpNext(List.of(CAT.id(), KEY.id()), List.of(CAT.id(), SWEDEN.id())));

        assertThat(UpNextRows.of(state).rows())
                .extracting(UpNextRowsTest::describe)
                .containsExactly("QUEUED", "QUEUED 1 Key C418", "LISTED", "LISTED 2 Sweden C418");
    }

    @Test
    void stacksTheRowsByTheirHeights() {
        UpNextRows rows = UpNextRows.of(
                library.withNowPlaying(SWEDEN, null).withUpNext(new UpNext(List.of(CAT.id()), List.of())));

        assertThat(rows.rows()).extracting(Row::top).containsExactly(0, 16, 38, 54);
        assertThat(rows.height()).isEqualTo(76);
        assertThat(rows.at(40)).isEqualTo(rows.rows().get(2));
        assertThat(rows.at(76)).isNull();
        assertThat(rows.queued()).extracting(TrackRow::trackId).containsExactly(CAT.id());
    }

    @Test
    void dropsAQueuedTrackBetweenTheOthers() {
        UpNextRows rows =
                UpNextRows.of(library.withUpNext(new UpNext(List.of(SWEDEN.id(), KEY.id(), CAT.id()), List.of())));
        List<TrackRow> queued = rows.queued();
        TrackRow sweden = queued.get(0);
        TrackRow cat = queued.get(2);
        int middleOfKey = queued.get(1).top() + UpNextRows.TRACK_HEIGHT / 2;
        int middleOfCat = cat.top() + UpNextRows.TRACK_HEIGHT / 2;

        assertThat(rows.drop(sweden, middleOfCat + 1)).isEqualTo(new UpNextRows.Drop(2, rows.height()));
        assertThat(rows.drop(sweden, middleOfKey + 1)).isEqualTo(new UpNextRows.Drop(1, cat.top()));
        assertThat(rows.drop(cat, 0)).isEqualTo(new UpNextRows.Drop(0, sweden.top()));
        assertThat(rows.drop(sweden, 0)).as("where it is").isNull();
    }

    private static String describe(Row row) {
        return switch (row) {
            case HeadingRow heading -> heading.part().name();
            case TrackRow track -> track.part() + " " + track.place() + " " + track.title() + " " + track.composers();
        };
    }

    private static Track track(String id, String title) {
        return new Track(id, title, "minecraft", null, List.of(C418), List.of(), null, List.of(), null);
    }
}
