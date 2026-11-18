package io.github.joaccog.spoticraft.common.ui;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.catalog.Place;
import io.github.joaccog.spoticraft.core.catalog.Track;
import java.util.List;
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

    private static Track track(String id, Place... places) {
        return new Track(id, id, "minecraft", null, List.of(), List.of(), null, List.of(places));
    }
}
