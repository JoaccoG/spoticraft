package io.github.joaccog.spoticraft.common.ui;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.common.ui.PlaylistRows.Row;
import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.catalog.Composer;
import io.github.joaccog.spoticraft.core.catalog.Track;
import io.github.joaccog.spoticraft.core.collections.Playlist;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class PlaylistRowsTest {
    private static final Composer C418 = new Composer("c418", "C418");
    private static final Track SWEDEN = track("minecraft:music/game/sweden", "Sweden");
    private static final Track CAT = track("minecraft:records/cat", "Cat");
    private static final String GONE = "othermod:music/old_tune";

    private final LibraryState library = LibraryState.EMPTY.withAlbums(AlbumGroup.of(List.of(SWEDEN, CAT)));

    @Test
    void listsTheTracksInThePlaylistsOrder() {
        PlaylistRows rows = PlaylistRows.of(playlist(CAT.id(), SWEDEN.id(), CAT.id()), library);

        assertThat(rows.rows()).extracting(Row::title).containsExactly("Cat", "Sweden", "Cat");
        assertThat(rows.rows()).extracting(Row::composers).containsOnly("C418");
        assertThat(rows.rows()).extracting(Row::place).containsExactly(0, 1, 2);
    }

    @Test
    void keepsATrackTheLibraryLostInItsPlaceAsUnavailable() {
        PlaylistRows rows = PlaylistRows.of(playlist(SWEDEN.id(), GONE, CAT.id()), library);

        Row gone = rows.rows().get(1);
        assertThat(gone.available()).isFalse();
        assertThat(gone.title()).isEqualTo("Old Tune");
        assertThat(rows.playable()).containsExactly(SWEDEN.id(), CAT.id());
        assertThat(rows.rows()).extracting(Row::playablePlace).containsExactly(0, -1, 1);
    }

    @Test
    void marksTheTrackThatPlays() {
        PlaylistRows rows = PlaylistRows.of(playlist(SWEDEN.id(), CAT.id()), library.withNowPlaying(CAT, null));

        assertThat(rows.rows()).extracting(Row::playing).containsExactly(false, true);
    }

    @Test
    void findsTheRowAtAHeight() {
        PlaylistRows rows = PlaylistRows.of(playlist(SWEDEN.id(), CAT.id()), library);

        assertThat(rows.height()).isEqualTo(2 * PlaylistRows.TRACK_HEIGHT);
        assertThat(rows.at(PlaylistRows.TRACK_HEIGHT + 1)).isEqualTo(rows.rows().get(1));
        assertThat(rows.at(rows.height())).isNull();
        assertThat(rows.at(-1)).isNull();
    }

    private static Playlist playlist(String... trackIds) {
        return new Playlist("p1", "Building", Instant.EPOCH, List.of(trackIds));
    }

    private static Track track(String id, String title) {
        return new Track(id, title, "minecraft", null, List.of(C418), List.of(), null, List.of());
    }
}
