package io.github.joaccog.spoticraft.core.context;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.api.source.SourceTrack;
import io.github.joaccog.spoticraft.api.source.TrackSource;
import io.github.joaccog.spoticraft.core.catalog.Catalog;
import io.github.joaccog.spoticraft.core.catalog.Dataset;
import io.github.joaccog.spoticraft.core.catalog.Place;
import io.github.joaccog.spoticraft.core.catalog.Placements;
import io.github.joaccog.spoticraft.core.collections.Playlist;
import io.github.joaccog.spoticraft.core.collections.PlaylistOrder;
import io.github.joaccog.spoticraft.core.collections.PlaylistStore;
import io.github.joaccog.spoticraft.core.collections.Playlists;
import io.github.joaccog.spoticraft.core.event.ExecutorEventBus;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GameMusicAdjustmentsTest {
    private static final String CLARK = "minecraft:music/game/clark";
    private static final String SWEDEN = "minecraft:music/game/sweden";
    private static final String ARIA_MATH = "minecraft:music/game/creative/aria_math";
    private static final String GONE = "othermod:music/old_tune";
    private static final Place SURVIVAL = Place.Situation.SURVIVAL;

    private final ExecutorEventBus events = new ExecutorEventBus(Runnable::run, (event, failure) -> {
        throw new AssertionError("A handler failed on " + event, failure);
    });
    private final SavedAdjustments store = new SavedAdjustments();
    private final List<AdjustmentsChanged> told = new ArrayList<>();
    private final Catalog catalog = new Catalog(Set.of(new Tracks(List.of(CLARK, SWEDEN, ARIA_MATH))), events);
    private final Playlists playlists =
            new Playlists(new NoPlaylists(), events, InstantSource.fixed(Instant.parse("2026-11-22T22:00:00Z")));
    private final GameMusicAdjustments adjustments = new GameMusicAdjustments(store, catalog, playlists, events);

    @BeforeEach
    void placeTheTracks() {
        catalog.refresh(
                Dataset.empty(),
                Placements.builder()
                        .event(
                                "minecraft:music.game",
                                false,
                                List.of(new Placements.SoundEntry.File(CLARK), new Placements.SoundEntry.File(SWEDEN)))
                        .build());
        playlists.start();
        events.subscribe(AdjustmentsChanged.class, Runnable::run, told::add);
    }

    @Test
    void playsTheVanillaTracksOfAPlaceUntilTheListenerChangesIt() {
        adjustments.start();

        assertThat(adjustments.tracks(SURVIVAL)).containsExactly(CLARK, SWEDEN);
        assertThat(told.getLast().adjustments()).isEmpty();
    }

    @Test
    void leavesATrackOutAndBringsItBackSavingEachChange() {
        adjustments.start();

        assertThat(adjustments.leaveOut(SURVIVAL, CLARK)).isTrue();
        assertThat(adjustments.leaveOut(SURVIVAL, CLARK)).isFalse();
        assertThat(adjustments.tracks(SURVIVAL)).containsExactly(SWEDEN);
        assertThat(store.saved).containsKey(SURVIVAL);

        assertThat(adjustments.bringBack(SURVIVAL, CLARK)).isTrue();
        assertThat(adjustments.tracks(SURVIVAL)).containsExactly(CLARK, SWEDEN);
        assertThat(store.saved).as("a place back to vanilla").isEmpty();
        assertThat(told.getLast().adjustments()).isEmpty();
    }

    @Test
    void playsAPlaylistAlongOrAloneLeavingOutTracksTheLibraryLacks() {
        Playlist made = playlists.create("Calm");
        playlists.add(made.id(), ARIA_MATH);
        playlists.add(made.id(), GONE);
        adjustments.start();

        adjustments.usePlaylist(SURVIVAL, made.id(), PlaylistUse.ADD);
        assertThat(adjustments.tracks(SURVIVAL)).containsExactly(CLARK, SWEDEN, ARIA_MATH);

        adjustments.usePlaylist(SURVIVAL, made.id(), PlaylistUse.ONLY);
        assertThat(adjustments.tracks(SURVIVAL)).containsExactly(ARIA_MATH);

        playlists.delete(made.id());
        assertThat(adjustments.tracks(SURVIVAL)).as("a deleted playlist").containsExactly(CLARK, SWEDEN);
    }

    @Test
    void takesAPlaceBackToVanilla() {
        adjustments.start();
        adjustments.leaveOut(SURVIVAL, CLARK);
        adjustments.usePlaylist(SURVIVAL, "p1", PlaylistUse.ONLY);

        assertThat(adjustments.reset(SURVIVAL)).isTrue();
        assertThat(adjustments.reset(SURVIVAL)).isFalse();
        assertThat(adjustments.adjustment(SURVIVAL)).isEqualTo(PlaceAdjustment.NONE);
        assertThat(adjustments.removePlaylist(SURVIVAL)).isFalse();
    }

    @Test
    void takesBackWhatWasSaved() {
        store.saved.put(SURVIVAL, PlaceAdjustment.NONE.leavingOut(SWEDEN));

        adjustments.start();

        assertThat(adjustments.tracks(SURVIVAL)).containsExactly(CLARK);
        assertThat(told.getLast().adjustments()).containsKey(SURVIVAL);
    }

    private static final class SavedAdjustments implements GameMusicStore {
        private final Map<Place, PlaceAdjustment> saved = new HashMap<>();

        @Override
        public Map<Place, PlaceAdjustment> load() {
            return Map.copyOf(saved);
        }

        @Override
        public void save(Map<Place, PlaceAdjustment> adjustments) {
            saved.clear();
            saved.putAll(adjustments);
        }
    }

    private static final class NoPlaylists implements PlaylistStore {
        @Override
        public List<Playlist> load() {
            return List.of();
        }

        @Override
        public void save(Playlist playlist) {}

        @Override
        public void delete(String id) {}

        @Override
        public PlaylistOrder loadOrder() {
            return PlaylistOrder.DEFAULT;
        }

        @Override
        public void saveOrder(PlaylistOrder order) {}
    }

    private record Tracks(List<String> ids) implements TrackSource {
        @Override
        public String id() {
            return "minecraft";
        }

        @Override
        public List<SourceTrack> tracks() {
            return ids.stream().map(SourceTrack::new).toList();
        }
    }
}
