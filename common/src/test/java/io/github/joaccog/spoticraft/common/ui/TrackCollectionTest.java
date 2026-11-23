package io.github.joaccog.spoticraft.common.ui;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.catalog.Place;
import io.github.joaccog.spoticraft.core.catalog.Track;
import io.github.joaccog.spoticraft.core.collections.Playlist;
import io.github.joaccog.spoticraft.core.collections.PlaylistSort;
import io.github.joaccog.spoticraft.core.context.PlaceAdjustment;
import io.github.joaccog.spoticraft.core.context.PlaylistUse;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TrackCollectionTest {
    private static final Place NETHER_WASTES = new Place.Biome("minecraft:nether_wastes");

    @Test
    void listsTheTracksTheGamePlaysInAPlace() {
        Track sweden = track("minecraft:music/game/sweden", Place.Situation.SURVIVAL, Place.Situation.CREATIVE);
        Track rubedo = track("minecraft:music/game/nether/rubedo", NETHER_WASTES);
        Track cat = track("minecraft:records/cat", new Place.MusicDisc("minecraft:music_disc.cat"));
        LibraryState library = LibraryState.EMPTY.withAlbums(AlbumGroup.of(List.of(sweden, rubedo, cat)));

        assertThat(new TrackCollection.OfPlace(Place.Situation.CREATIVE).tracks(library))
                .containsExactly(sweden.id());
        assertThat(new TrackCollection.OfPlace(NETHER_WASTES).tracks(library)).containsExactly(rubedo.id());
        assertThat(new TrackCollection.OfPlace(Place.Situation.CREDITS).tracks(library))
                .isEmpty();
    }

    @Test
    void showsThePlaylistOfAPlaceUnderItsNameAndTheTracksLeftOutFaint() {
        Track clark = track("minecraft:music/game/clark", Place.Situation.SURVIVAL);
        Track sweden = track("minecraft:music/game/sweden", Place.Situation.SURVIVAL);
        Track aria = track("minecraft:music/game/creative/aria_math", Place.Situation.CREATIVE);
        Playlist calm = new Playlist("p1", "Calm", Instant.EPOCH, List.of(aria.id()));
        TrackCollection.OfPlace survival = new TrackCollection.OfPlace(Place.Situation.SURVIVAL);
        LibraryState added = LibraryState.EMPTY
                .withAlbums(AlbumGroup.of(List.of(clark, sweden, aria)))
                .withPlaylists(List.of(calm), PlaylistSort.RECENT)
                .withAdjustments(Map.of(
                        Place.Situation.SURVIVAL,
                        PlaceAdjustment.NONE.leavingOut(clark.id()).withPlaylist("p1", PlaylistUse.ADD)));

        assertThat(survival.tracks(added)).containsExactly(clark.id(), sweden.id(), aria.id());
        assertThat(survival.plays(added)).containsExactly(sweden.id(), aria.id());
        assertThat(survival.headingBefore(added, 2)).isNotNull();
        assertThat(survival.faint(added, 0, clark.id())).isTrue();
        assertThat(survival.remove(added, 0, clark.id()))
                .isEqualTo(new LibraryIntent.BringBack(Place.Situation.SURVIVAL, clark.id()));
        assertThat(survival.remove(added, 1, sweden.id()))
                .isEqualTo(new LibraryIntent.LeaveOut(Place.Situation.SURVIVAL, sweden.id()));
        assertThat(survival.removeLabel(added, 2, aria.id()))
                .as("a track of the playlist")
                .isNull();

        LibraryState only = added.withAdjustments(
                Map.of(Place.Situation.SURVIVAL, PlaceAdjustment.NONE.withPlaylist("p1", PlaylistUse.ONLY)));
        assertThat(survival.plays(only)).containsExactly(aria.id());
        assertThat(survival.faint(only, 1, sweden.id())).isTrue();
        assertThat(survival.removeLabel(only, 1, sweden.id())).isNull();
    }

    private static Track track(String id, Place... places) {
        return new Track(id, id, "minecraft", null, List.of(), List.of(), null, List.of(places));
    }
}
