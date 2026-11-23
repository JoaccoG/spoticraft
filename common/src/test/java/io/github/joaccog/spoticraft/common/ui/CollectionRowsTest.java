package io.github.joaccog.spoticraft.common.ui;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.common.ui.CollectionRows.Row;
import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.catalog.Composer;
import io.github.joaccog.spoticraft.core.catalog.Track;
import java.util.List;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

class CollectionRowsTest {
    private static final Composer C418 = new Composer("c418", "C418");
    private static final Track SWEDEN = track("minecraft:music/game/sweden", "Sweden");
    private static final Track CAT = track("minecraft:records/cat", "Cat");
    private static final String GONE = "othermod:music/old_tune";

    private final LibraryState library = LibraryState.EMPTY.withAlbums(AlbumGroup.of(List.of(SWEDEN, CAT)));

    @Test
    void listsTheTracksInThePlaylistsOrder() {
        CollectionRows rows = CollectionRows.of(playlist(CAT.id(), SWEDEN.id(), CAT.id()), library);

        assertThat(rows.rows()).extracting(Row::title).containsExactly("Cat", "Sweden", "Cat");
        assertThat(rows.rows()).extracting(Row::composers).containsOnly("C418");
        assertThat(rows.rows()).extracting(Row::place).containsExactly(0, 1, 2);
    }

    @Test
    void keepsATrackTheLibraryLostInItsPlaceAsUnavailable() {
        CollectionRows rows = CollectionRows.of(playlist(SWEDEN.id(), GONE, CAT.id()), library);

        Row gone = rows.rows().get(1);
        assertThat(gone.available()).isFalse();
        assertThat(gone.title()).isEqualTo("Old Tune");
        assertThat(rows.playable()).containsExactly(SWEDEN.id(), CAT.id());
        assertThat(rows.rows()).extracting(Row::playablePlace).containsExactly(0, -1, 1);
    }

    @Test
    void marksTheTrackThatPlays() {
        CollectionRows rows = CollectionRows.of(playlist(SWEDEN.id(), CAT.id()), library.withNowPlaying(CAT, null));

        assertThat(rows.rows()).extracting(Row::playing).containsExactly(false, true);
    }

    @Test
    void findsTheRowAtAHeight() {
        CollectionRows rows = CollectionRows.of(playlist(SWEDEN.id(), CAT.id()), library);

        assertThat(rows.height()).isEqualTo(2 * CollectionRows.TRACK_HEIGHT);
        assertThat(rows.at(CollectionRows.TRACK_HEIGHT + 1))
                .isEqualTo(rows.rows().get(1));
        assertThat(rows.at(rows.height())).isNull();
        assertThat(rows.at(-1)).isNull();
    }

    @Test
    void dropsATrackBetweenTheOthers() {
        CollectionRows rows = CollectionRows.of(playlist(SWEDEN.id(), CAT.id(), SWEDEN.id()), library);
        Row first = rows.rows().get(0);
        Row last = rows.rows().get(2);
        int height = CollectionRows.TRACK_HEIGHT;

        assertThat(rows.drop(first, rows.height())).isEqualTo(new CollectionRows.Drop(2, rows.height()));
        assertThat(rows.drop(first, height + height / 2 + 1)).isEqualTo(new CollectionRows.Drop(1, last.top()));
        assertThat(rows.drop(last, 0)).isEqualTo(new CollectionRows.Drop(0, first.top()));
        assertThat(rows.drop(first, 0)).as("where it is").isNull();
        assertThat(rows.drop(last, rows.height())).as("where it is").isNull();
    }

    @Test
    void putsTheCollectionsHeadingsBetweenTheRows() {
        CollectionRows rows = CollectionRows.of(
                List.of(SWEDEN.id(), CAT.id()),
                library,
                place -> place == 1 ? Component.literal("Records") : null,
                (place, trackId) -> place == 0);

        int height = CollectionRows.TRACK_HEIGHT;
        assertThat(rows.headings()).extracting(CollectionRows.Heading::top).containsExactly(height);
        assertThat(rows.rows()).extracting(Row::top).containsExactly(0, 2 * height);
        assertThat(rows.rows()).extracting(Row::faint).containsExactly(true, false);
        assertThat(rows.height()).isEqualTo(3 * height);
        assertThat(rows.at(height + 1)).as("the heading").isNull();
        assertThat(rows.at(2 * height + 1)).isEqualTo(rows.rows().get(1));
    }

    private static List<String> playlist(String... trackIds) {
        return List.of(trackIds);
    }

    private static Track track(String id, String title) {
        return new Track(id, title, "minecraft", null, List.of(C418), List.of(), null, List.of());
    }
}
