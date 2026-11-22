package io.github.joaccog.spoticraft.core.context;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class PlaceAdjustmentTest {
    private static final List<String> OWN = List.of("clark", "sweden", "minecraft");
    private static final List<String> PLAYLIST = List.of("aria_math", "sweden");

    @Test
    void playsTheVanillaTracksWithoutChanges() {
        assertThat(PlaceAdjustment.NONE.adjusts()).isFalse();
        assertThat(PlaceAdjustment.NONE.tracks(OWN, null)).containsExactlyElementsOf(OWN);
    }

    @Test
    void leavesOutTheTracksTheListenerTookOut() {
        PlaceAdjustment adjustment = PlaceAdjustment.NONE.leavingOut("clark").leavingOut("clark");

        assertThat(adjustment.adjusts()).isTrue();
        assertThat(adjustment.leftOut()).containsExactly("clark");
        assertThat(adjustment.tracks(OWN, null)).containsExactly("sweden", "minecraft");
        assertThat(adjustment.bringingBack("clark").tracks(OWN, null)).containsExactlyElementsOf(OWN);
    }

    @Test
    void addsThePlaylistToTheOwnTracksOnce() {
        PlaceAdjustment adjustment = PlaceAdjustment.NONE.leavingOut("clark").withPlaylist("p1", PlaylistUse.ADD);

        assertThat(adjustment.tracks(OWN, PLAYLIST)).containsExactly("sweden", "minecraft", "aria_math");
    }

    @Test
    void playsOnlyThePlaylistWhileItHasTracks() {
        PlaceAdjustment adjustment = PlaceAdjustment.NONE.withPlaylist("p1", PlaylistUse.ONLY);

        assertThat(adjustment.tracks(OWN, PLAYLIST)).containsExactlyElementsOf(PLAYLIST);
        assertThat(adjustment.tracks(OWN, List.of())).as("an empty playlist").containsExactlyElementsOf(OWN);
        assertThat(adjustment.tracks(OWN, null)).as("a deleted playlist").containsExactlyElementsOf(OWN);
    }

    @Test
    void forgetsThePlaylistButKeepsTheTracksLeftOut() {
        PlaceAdjustment adjustment = PlaceAdjustment.NONE
                .leavingOut("clark")
                .withPlaylist("p1", PlaylistUse.ONLY)
                .withoutPlaylist();

        assertThat(adjustment.playlistId()).isNull();
        assertThat(adjustment.tracks(OWN, PLAYLIST)).containsExactly("sweden", "minecraft");
    }
}
