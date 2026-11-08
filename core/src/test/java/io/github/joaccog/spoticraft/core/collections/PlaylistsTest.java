package io.github.joaccog.spoticraft.core.collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.joaccog.spoticraft.core.event.ExecutorEventBus;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PlaylistsTest {
    private static final String SWEDEN = "minecraft:music/game/sweden";
    private static final String CAT = "minecraft:records/cat";
    private static final String WET_HANDS = "minecraft:music/game/wet_hands";
    private static final Instant START = Instant.parse("2026-11-07T23:00:00Z");

    private final List<Throwable> failures = new ArrayList<>();
    private final ExecutorEventBus events =
            new ExecutorEventBus(Runnable::run, (event, failure) -> failures.add(failure));
    private final SavedPlaylists store = new SavedPlaylists();
    private final FakeClock clock = new FakeClock();
    private final List<PlaylistsChanged> told = new ArrayList<>();
    private int made;

    private Playlists started() {
        Playlists playlists = new Playlists(store, events, clock, () -> "p" + ++made);
        events.subscribe(PlaylistsChanged.class, Runnable::run, told::add);
        playlists.start();
        return playlists;
    }

    @Test
    void takesBackTheSavedPlaylistsTheNewestFirst() {
        store.save(new Playlist("old", "Old", START, List.of()));
        store.save(new Playlist("new", "New", START.plusSeconds(60), List.of()));

        Playlists playlists = started();

        assertThat(playlists.shown()).extracting(Playlist::id).containsExactly("new", "old");
        assertThat(told.getLast().playlists()).extracting(Playlist::id).containsExactly("new", "old");
    }

    @Test
    void makesAnEmptyPlaylistAndSavesIt() {
        Playlists playlists = started();

        Playlist made = playlists.create("Building");

        assertThat(made).isEqualTo(new Playlist("p1", "Building", START, List.of()));
        assertThat(store.saved).containsValue(made);
        assertThat(told.getLast().playlists()).containsExactly(made);
    }

    @Test
    void listsANewPlaylistFirst() {
        Playlists playlists = started();
        playlists.create("Building");
        clock.advance(Duration.ofMinutes(1));

        playlists.create("Night");

        assertThat(playlists.shown()).extracting(Playlist::name).containsExactly("Night", "Building");
    }

    @Test
    void refusesABlankName() {
        Playlists playlists = started();

        assertThatThrownBy(() -> playlists.create(" ")).isInstanceOf(IllegalArgumentException.class);
        assertThat(store.saved).isEmpty();
    }

    @Test
    void renamesAPlaylist() {
        Playlists playlists = started();
        Playlist made = playlists.create("Building");

        assertThat(playlists.rename(made.id(), "Night build")).isTrue();

        assertThat(playlists.playlist(made.id())).hasValue(made.renamed("Night build"));
        assertThat(store.saved).containsValue(made.renamed("Night build"));
        assertThat(told.getLast().playlists()).extracting(Playlist::name).containsExactly("Night build");
    }

    @Test
    void deletesAPlaylist() {
        Playlists playlists = started();
        Playlist made = playlists.create("Building");

        assertThat(playlists.delete(made.id())).isTrue();

        assertThat(playlists.shown()).isEmpty();
        assertThat(store.saved).isEmpty();
        assertThat(told.getLast().playlists()).isEmpty();
    }

    @Test
    void leavesAPlaylistItDoesNotHaveAlone() {
        Playlists playlists = started();
        int announced = told.size();

        assertThat(playlists.rename("gone", "Night")).isFalse();
        assertThat(playlists.delete("gone")).isFalse();

        assertThat(told).hasSize(announced);
        assertThat(failures).isEmpty();
    }

    @Test
    void addsTracksInTheOrderGiven() {
        Playlists playlists = started();
        Playlist made = playlists.create("Building");

        playlists.add(made.id(), SWEDEN);
        playlists.add(made.id(), CAT);
        playlists.add(made.id(), SWEDEN);

        assertThat(store.saved.values())
                .singleElement()
                .extracting(Playlist::tracks)
                .isEqualTo(List.of(SWEDEN, CAT, SWEDEN));
        assertThat(told.getLast().playlists().getFirst().tracks()).containsExactly(SWEDEN, CAT, SWEDEN);
    }

    @Test
    void takesOutTheTrackAtThePlaceSeen() {
        Playlists playlists = withTracks(SWEDEN, CAT, SWEDEN);

        assertThat(playlists.remove("p1", 2, SWEDEN)).isTrue();

        assertThat(tracks(playlists)).containsExactly(SWEDEN, CAT);
    }

    @Test
    void leavesATrackThatMovedMeanwhileWhereItIs() {
        Playlists playlists = withTracks(SWEDEN, CAT);

        assertThat(playlists.remove("p1", 0, CAT)).isFalse();
        assertThat(playlists.move("p1", 1, 0, SWEDEN)).isFalse();

        assertThat(tracks(playlists)).containsExactly(SWEDEN, CAT);
    }

    @Test
    void movesATrackToAnotherPlace() {
        Playlists playlists = withTracks(SWEDEN, CAT, WET_HANDS);

        assertThat(playlists.move("p1", 0, 2, SWEDEN)).isTrue();

        assertThat(tracks(playlists)).containsExactly(CAT, WET_HANDS, SWEDEN);
        assertThat(store.saved.get("p1")).isEqualTo(playlists.playlist("p1").orElseThrow());
    }

    @Test
    void movesNoTrackPastTheEnd() {
        Playlists playlists = withTracks(SWEDEN, CAT);

        assertThat(playlists.move("p1", 0, 2, SWEDEN)).isFalse();
        assertThat(playlists.move("p1", 0, -1, SWEDEN)).isFalse();
    }

    @Test
    void editsNoPlaylistItDoesNotHave() {
        Playlists playlists = started();

        assertThat(playlists.add("gone", SWEDEN)).isFalse();
        assertThat(playlists.remove("gone", 0, SWEDEN)).isFalse();
        assertThat(playlists.move("gone", 0, 0, SWEDEN)).isFalse();
    }

    @Test
    void sortsThePlaylistsByName() {
        Playlists playlists = started();
        playlists.create("nether");
        playlists.create("Building");
        playlists.create("Éxploring");

        playlists.sort(PlaylistSort.NAME);

        assertThat(playlists.shown()).extracting(Playlist::name).containsExactly("Building", "Éxploring", "nether");
        assertThat(told.getLast().sort()).isEqualTo(PlaylistSort.NAME);
        assertThat(store.order.sort()).isEqualTo(PlaylistSort.NAME);
    }

    @Test
    void startsTheOrderByHandFromTheOrderShown() {
        Playlists playlists = started();
        playlists.create("Nether");
        clock.advance(Duration.ofMinutes(1));
        playlists.create("Building");
        playlists.sort(PlaylistSort.NAME);

        playlists.sort(PlaylistSort.CUSTOM);

        assertThat(playlists.shown()).extracting(Playlist::name).containsExactly("Building", "Nether");
    }

    @Test
    void movesAPlaylistWhileSortedByHand() {
        Playlists playlists = started();
        playlists.create("Nether");
        clock.advance(Duration.ofMinutes(1));
        playlists.create("Building");
        clock.advance(Duration.ofMinutes(1));
        playlists.create("Night");
        playlists.sort(PlaylistSort.CUSTOM);

        assertThat(playlists.reorder(0, 2, "p3")).isTrue();

        assertThat(playlists.shown()).extracting(Playlist::name).containsExactly("Building", "Nether", "Night");
        assertThat(store.order).isEqualTo(new PlaylistOrder(PlaylistSort.CUSTOM, List.of("p2", "p1", "p3")));
    }

    @Test
    void keepsTheOrderByHandWhileSortedAnotherWay() {
        Playlists playlists = started();
        playlists.create("Nether");
        clock.advance(Duration.ofMinutes(1));
        playlists.create("Building");
        playlists.sort(PlaylistSort.CUSTOM);
        playlists.reorder(0, 1, "p2");
        playlists.sort(PlaylistSort.RECENT);

        playlists.sort(PlaylistSort.CUSTOM);

        assertThat(playlists.shown()).extracting(Playlist::name).containsExactly("Nether", "Building");
    }

    @Test
    void movesNoPlaylistWhileSortedAnotherWay() {
        Playlists playlists = started();
        playlists.create("Nether");
        playlists.create("Building");

        assertThat(playlists.reorder(0, 1, "p2")).isFalse();
    }

    @Test
    void putsANewPlaylistOnTopOfTheOrderByHand() {
        Playlists playlists = started();
        playlists.create("Nether");
        playlists.sort(PlaylistSort.CUSTOM);

        playlists.create("Building");

        assertThat(playlists.shown()).extracting(Playlist::name).containsExactly("Building", "Nether");
    }

    @Test
    void takesBackTheSavedOrder() {
        store.save(new Playlist("a", "A", START, List.of()));
        store.save(new Playlist("b", "B", START.plusSeconds(60), List.of()));
        store.order = new PlaylistOrder(PlaylistSort.CUSTOM, List.of("a", "gone", "b"));

        Playlists playlists = started();

        assertThat(playlists.sort()).isEqualTo(PlaylistSort.CUSTOM);
        assertThat(playlists.shown()).extracting(Playlist::id).containsExactly("a", "b");
    }

    @Test
    void listsAPlaylistTheOrderDoesNotNameFirst() {
        store.save(new Playlist("a", "A", START, List.of()));
        store.save(new Playlist("copied", "Copied", START.plusSeconds(60), List.of()));
        store.order = new PlaylistOrder(PlaylistSort.CUSTOM, List.of("a"));

        Playlists playlists = started();

        assertThat(playlists.shown()).extracting(Playlist::id).containsExactly("copied", "a");
    }

    @Test
    void dropsADeletedPlaylistFromTheOrder() {
        Playlists playlists = started();
        playlists.create("Nether");
        playlists.create("Building");
        playlists.sort(PlaylistSort.CUSTOM);

        playlists.delete("p1");

        assertThat(store.order.custom()).containsExactly("p2");
    }

    private Playlists withTracks(String... trackIds) {
        Playlists playlists = started();
        Playlist made = playlists.create("Building");
        for (String trackId : trackIds) {
            playlists.add(made.id(), trackId);
        }
        return playlists;
    }

    private static List<String> tracks(Playlists playlists) {
        return playlists.playlist("p1").orElseThrow().tracks();
    }

    private static final class FakeClock implements InstantSource {
        private Instant now = START;

        @Override
        public Instant instant() {
            return now;
        }

        void advance(Duration time) {
            now = now.plus(time);
        }
    }
}
