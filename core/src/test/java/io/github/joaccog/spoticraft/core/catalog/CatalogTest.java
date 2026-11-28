package io.github.joaccog.spoticraft.core.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.api.source.SourceChanged;
import io.github.joaccog.spoticraft.api.source.SourceTrack;
import io.github.joaccog.spoticraft.api.source.TrackSource;
import io.github.joaccog.spoticraft.api.source.TrackTags;
import io.github.joaccog.spoticraft.core.event.ExecutorEventBus;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CatalogTest {
    private final ExecutorEventBus events = new ExecutorEventBus(Runnable::run, (event, failure) -> {
        throw new AssertionError("A handler failed on " + event, failure);
    });
    private final List<CatalogEvent> published = new ArrayList<>();
    private final FakeSource vanilla = new FakeSource("minecraft");
    private final FakeSource mod = new FakeSource("othermod");
    private final Catalog catalog = new Catalog(new LinkedHashSet<>(List.of(vanilla, mod)), events);

    @BeforeEach
    void recordEvents() {
        events.subscribe(CatalogEvent.class, Runnable::run, published::add);
    }

    @Test
    void isEmptyUntilTheFirstRefresh() {
        vanilla.provide("minecraft:music/game/clark");

        assertThat(catalog.tracks()).isEmpty();
        assertThat(published).isEmpty();
    }

    @Test
    void gathersTheTracksOfEverySourceSortedById() {
        vanilla.provide("minecraft:records/cat", "minecraft:music/game/clark");
        mod.provide("othermod:music/boss");

        catalog.refresh(Dataset.empty(), Placements.none());

        assertThat(catalog.tracks())
                .containsExactly(
                        uncurated("minecraft:music/game/clark", "Clark", "minecraft"),
                        uncurated("minecraft:records/cat", "Cat", "minecraft"),
                        uncurated("othermod:music/boss", "Boss", "othermod"));
    }

    @Test
    void findsATrackById() {
        vanilla.provide("minecraft:records/cat");

        catalog.refresh(Dataset.empty(), Placements.none());

        assertThat(catalog.track("minecraft:records/cat"))
                .contains(uncurated("minecraft:records/cat", "Cat", "minecraft"));
        assertThat(catalog.track("minecraft:records/dog")).isEmpty();
    }

    @Test
    void replacesTheTracksOnEveryRefresh() {
        vanilla.provide("minecraft:music/game/clark");
        catalog.refresh(Dataset.empty(), Placements.none());

        vanilla.provide("minecraft:records/cat");
        catalog.refresh(Dataset.empty(), Placements.none());

        assertThat(catalog.tracks()).extracting(Track::id).containsExactly("minecraft:records/cat");
    }

    @Test
    void keepsTheFirstSourcesTrackWhenTwoProvideTheSameId() {
        vanilla.provide("minecraft:music/game/clark");
        mod.provide("minecraft:music/game/clark");

        catalog.refresh(Dataset.empty(), Placements.none());

        assertThat(catalog.tracks()).extracting(Track::source).containsExactly("minecraft");
    }

    @Test
    void announcesEveryRefreshWithTheTrackCount() {
        vanilla.provide("minecraft:music/game/clark", "minecraft:records/cat");
        catalog.refresh(Dataset.empty(), Placements.none());

        vanilla.provide();
        catalog.refresh(Dataset.empty(), Placements.none());

        assertThat(published).containsExactly(new CatalogUpdated(2, 0, 0), new CatalogUpdated(0, 0, 0));
    }

    @Test
    void givesEachTrackWhatTheDatasetKnowsAboutIt() {
        Composer c418 = new Composer("c418", "C418");
        Tag calm = new Tag("calm", TagKind.MOOD, "Calm", "Quiet music");
        Dataset dataset = Dataset.builder()
                .composers(List.of(c418))
                .tags(List.of(calm))
                .album(new DatasetAlbum(
                        "volume-alpha",
                        "Minecraft - Volume Alpha",
                        2011,
                        List.of("c418"),
                        List.of(new DatasetTrack(
                                "minecraft:music/game/sweden", "Sweden", "Alpha v1.0.4", List.of(), List.of("calm")))))
                .build();
        vanilla.provide("minecraft:music/game/sweden", "minecraft:music/game/aerie");

        catalog.refresh(dataset, Placements.none());

        assertThat(catalog.tracks())
                .containsExactly(
                        uncurated("minecraft:music/game/aerie", "Aerie", "minecraft"),
                        new Track(
                                "minecraft:music/game/sweden",
                                "Sweden",
                                "minecraft",
                                new Album("volume-alpha", "Minecraft - Volume Alpha", 2011),
                                List.of(c418),
                                List.of(calm),
                                "Alpha v1.0.4",
                                List.of(),
                                null));
        assertThat(published).containsExactly(new CatalogUpdated(2, 1, 0));
    }

    @Test
    void givesEachTrackThePlacesTheGamePlaysItIn() {
        vanilla.provide("minecraft:music/game/sweden", "minecraft:records/cat", "minecraft:music/game/unused");
        Placements placements = Placements.builder()
                .event(
                        "minecraft:music.game",
                        false,
                        List.of(new Placements.SoundEntry.File("minecraft:music/game/sweden")))
                .event(
                        "minecraft:music_disc.cat",
                        false,
                        List.of(new Placements.SoundEntry.File("minecraft:records/cat")))
                .build();

        catalog.refresh(Dataset.empty(), placements);

        assertThat(catalog.track("minecraft:music/game/sweden"))
                .map(Track::places)
                .contains(List.of(Place.Situation.SURVIVAL));
        assertThat(catalog.track("minecraft:records/cat"))
                .map(Track::places)
                .contains(List.of(new Place.MusicDisc("minecraft:music_disc.cat")));
        assertThat(catalog.track("minecraft:music/game/unused"))
                .map(Track::places)
                .contains(List.of());
        assertThat(published).containsExactly(new CatalogUpdated(3, 0, 2));
    }

    @Test
    void asksTheSourcesAgainWhenOneSaysItsTracksChanged() {
        Dataset dataset = Dataset.builder()
                .album(new DatasetAlbum(
                        "volume-alpha",
                        "Minecraft - Volume Alpha",
                        2011,
                        List.of(),
                        List.of(new DatasetTrack(
                                "minecraft:music/game/sweden", "Sweden", "1.0", List.of(), List.of()))))
                .build();
        catalog.start();
        vanilla.provide("minecraft:music/game/sweden");
        catalog.refresh(dataset, Placements.none());

        mod.provide("othermod:music/boss");
        events.publish(new SourceChanged("othermod"));

        assertThat(catalog.tracks())
                .extracting(Track::id)
                .containsExactly("minecraft:music/game/sweden", "othermod:music/boss");
        assertThat(catalog.track("minecraft:music/game/sweden"))
                .map(Track::curated)
                .contains(true);
        assertThat(published).containsExactly(new CatalogUpdated(1, 1, 0), new CatalogUpdated(2, 1, 0));
    }

    @Test
    void waitsForTheFirstRefreshBeforeAskingTheSourcesAgain() {
        catalog.start();
        vanilla.provide("minecraft:records/cat");

        events.publish(new SourceChanged("minecraft"));

        assertThat(catalog.tracks()).isEmpty();
        assertThat(published).isEmpty();
    }

    @Test
    void titlesATrackTheDatasetDoesNotDescribeAsItsSourceDoes() {
        vanilla.provide("minecraft:records/cat");
        mod.tracks = List.of(new SourceTrack("import:sha256/ab12", TrackTags.titled("My Song")));

        catalog.refresh(Dataset.empty(), Placements.none());

        assertThat(catalog.track("import:sha256/ab12")).map(Track::title).contains("My Song");
        assertThat(catalog.track("minecraft:records/cat")).map(Track::title).contains("Cat");
    }

    @Test
    void describesATrackTheDatasetDoesNotKnowWithItsTags() {
        mod.tracks = List.of(
                new SourceTrack(
                        "import:sha256/ab12",
                        new TrackTags("Pigstep (Cover)", List.of("Lena Raine", "Nova"), "Nether Nights", 2021, 3)),
                new SourceTrack("import:sha256/cd34", new TrackTags("Ember", List.of(), "Nether Nights", 2021, 1)));

        catalog.refresh(Dataset.empty(), Placements.none());

        Album album = new Album("tags:nether-nights", "Nether Nights", 2021);
        assertThat(catalog.track("import:sha256/ab12"))
                .contains(new Track(
                        "import:sha256/ab12",
                        "Pigstep (Cover)",
                        "othermod",
                        album,
                        List.of(new Composer("lena-raine", "Lena Raine"), new Composer("nova", "Nova")),
                        List.of(),
                        null,
                        List.of(),
                        3));
        assertThat(catalog.track("import:sha256/cd34")).map(Track::album).contains(album);
        assertThat(published).containsExactly(new CatalogUpdated(2, 0, 0));
    }

    @Test
    void givesTheTracksOfAnAlbumOneAlbumWhateverYearTheirTagsTell() {
        mod.tracks = List.of(
                new SourceTrack("import:sha256/a1", new TrackTags("Dawn", List.of(), "Test Album", 2024, 1)),
                new SourceTrack("import:sha256/b2", new TrackTags("Noon", List.of(), "Test Album", null, 2)),
                new SourceTrack("import:sha256/c3", new TrackTags("Dusk", List.of(), "Test Album", 2023, 3)));

        catalog.refresh(Dataset.empty(), Placements.none());

        assertThat(catalog.tracks())
                .extracting(Track::album)
                .containsOnly(new Album("tags:test-album", "Test Album", 2023));
    }

    @Test
    void leavesOutDatasetEntriesForTracksNoSourceProvides() {
        Dataset dataset = Dataset.builder()
                .album(new DatasetAlbum(
                        "volume-alpha",
                        "Minecraft - Volume Alpha",
                        2011,
                        List.of(),
                        List.of(new DatasetTrack(
                                "minecraft:music/game/sweden", "Sweden", "1.0", List.of(), List.of()))))
                .build();

        catalog.refresh(dataset, Placements.none());

        assertThat(catalog.tracks()).isEmpty();
    }

    private static Track uncurated(String id, String title, String source) {
        return new Track(id, title, source, null, List.of(), List.of(), null, List.of(), null);
    }

    private static final class FakeSource implements TrackSource {
        private final String id;
        private List<SourceTrack> tracks = List.of();

        FakeSource(String id) {
            this.id = id;
        }

        void provide(String... ids) {
            tracks = Arrays.stream(ids).map(SourceTrack::new).toList();
        }

        @Override
        public String id() {
            return id;
        }

        @Override
        public List<SourceTrack> tracks() {
            return tracks;
        }
    }
}
