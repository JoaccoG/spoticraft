package io.github.joaccog.spoticraft.core.insights;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.core.catalog.Album;
import io.github.joaccog.spoticraft.core.catalog.Composer;
import io.github.joaccog.spoticraft.core.catalog.Track;
import io.github.joaccog.spoticraft.core.insights.ListeningStats.Ranked;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ListeningStatsTest {
    private static final Composer C418 = new Composer("c418", "C418");
    private static final Composer RAINE = new Composer("lena_raine", "Lena Raine");
    private static final Album ALPHA = new Album("volume_alpha", "Volume Alpha", 2011);
    private static final Album NETHER = new Album("nether_update", "Nether Update", 2020);
    private static final Track SWEDEN = track("minecraft:music/game/sweden", "Sweden", ALPHA, C418);
    private static final Track CAT = track("minecraft:records/cat", "Cat", ALPHA, C418);
    private static final Track PIGSTEP = track("minecraft:records/pigstep", "Pigstep", NETHER, RAINE);
    private static final Map<String, Track> CATALOG = Map.of(SWEDEN.id(), SWEDEN, CAT.id(), CAT, PIGSTEP.id(), PIGSTEP);

    @Test
    void addsUpTheTimeAndTheListens() {
        ListeningStats stats = stats(
                new TrackListening(SWEDEN.id(), Duration.ofMinutes(10), 3),
                new TrackListening(PIGSTEP.id(), Duration.ofMinutes(4), 2));

        assertThat(stats.listened()).isEqualTo(Duration.ofMinutes(14));
        assertThat(stats.listens()).isEqualTo(5);
        assertThat(stats.period()).isEqualTo(StatsPeriod.WEEK);
    }

    @Test
    void ranksTracksAlbumsAndComposersByTimeListened() {
        ListeningStats stats = stats(
                new TrackListening(PIGSTEP.id(), Duration.ofMinutes(9), 3),
                new TrackListening(SWEDEN.id(), Duration.ofMinutes(6), 2),
                new TrackListening(CAT.id(), Duration.ofMinutes(5), 1));

        assertThat(stats.topTracks()).extracting(Ranked::name).containsExactly("Pigstep", "Sweden", "Cat");
        assertThat(stats.topAlbums())
                .containsExactly(
                        new Ranked(ALPHA.id(), "Volume Alpha", Duration.ofMinutes(11)),
                        new Ranked(NETHER.id(), "Nether Update", Duration.ofMinutes(9)));
        assertThat(stats.topComposers())
                .containsExactly(
                        new Ranked(C418.id(), "C418", Duration.ofMinutes(11)),
                        new Ranked(RAINE.id(), "Lena Raine", Duration.ofMinutes(9)));
    }

    @Test
    void namesATrackTheCatalogLostFromItsId() {
        ListeningStats stats = stats(new TrackListening("othermod:music/old_tune", Duration.ofMinutes(2), 1));

        assertThat(stats.topTracks())
                .containsExactly(new Ranked("othermod:music/old_tune", "Old Tune", Duration.ofMinutes(2)));
        assertThat(stats.topAlbums()).isEmpty();
        assertThat(stats.topComposers()).isEmpty();
    }

    @Test
    void ranksTheTopTenTracks() {
        ListeningStats stats = stats(IntStream.range(0, 12)
                .mapToObj(number -> new TrackListening("test:track_" + number, Duration.ofMinutes(number + 1), 1))
                .toArray(TrackListening[]::new));

        assertThat(stats.topTracks()).hasSize(ListeningStats.TOP_TRACKS);
        assertThat(stats.topTracks().getFirst().id()).isEqualTo("test:track_11");
    }

    @Test
    void isEmptyWithoutListening() {
        assertThat(stats()).isEqualTo(ListeningStats.empty(StatsPeriod.WEEK));
    }

    private static ListeningStats stats(TrackListening... listening) {
        return ListeningStats.of(StatsPeriod.WEEK, List.of(listening), id -> Optional.ofNullable(CATALOG.get(id)));
    }

    private static Track track(String id, String title, Album album, Composer composer) {
        return new Track(id, title, "minecraft", album, List.of(composer), List.of(), null, List.of(), null);
    }
}
