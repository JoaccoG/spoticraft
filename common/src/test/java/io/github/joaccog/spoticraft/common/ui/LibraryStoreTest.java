package io.github.joaccog.spoticraft.common.ui;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.api.source.SourceTrack;
import io.github.joaccog.spoticraft.api.source.TrackSource;
import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.catalog.Catalog;
import io.github.joaccog.spoticraft.core.catalog.Dataset;
import io.github.joaccog.spoticraft.core.catalog.Place;
import io.github.joaccog.spoticraft.core.catalog.Placements;
import io.github.joaccog.spoticraft.core.catalog.Track;
import io.github.joaccog.spoticraft.core.collections.Likes;
import io.github.joaccog.spoticraft.core.collections.NeverPlay;
import io.github.joaccog.spoticraft.core.collections.Playlist;
import io.github.joaccog.spoticraft.core.collections.PlaylistOrder;
import io.github.joaccog.spoticraft.core.collections.PlaylistSort;
import io.github.joaccog.spoticraft.core.collections.PlaylistStore;
import io.github.joaccog.spoticraft.core.collections.Playlists;
import io.github.joaccog.spoticraft.core.collections.TrackListStore;
import io.github.joaccog.spoticraft.core.context.GameMusicAdjustments;
import io.github.joaccog.spoticraft.core.context.GameMusicStore;
import io.github.joaccog.spoticraft.core.context.PlaceAdjustment;
import io.github.joaccog.spoticraft.core.context.PlaylistUse;
import io.github.joaccog.spoticraft.core.event.ExecutorEventBus;
import io.github.joaccog.spoticraft.core.insights.Listen;
import io.github.joaccog.spoticraft.core.insights.ListeningHistory;
import io.github.joaccog.spoticraft.core.insights.ListeningStatistics;
import io.github.joaccog.spoticraft.core.insights.RecentTrack;
import io.github.joaccog.spoticraft.core.insights.RecentlyPlayed;
import io.github.joaccog.spoticraft.core.insights.StatsPeriod;
import io.github.joaccog.spoticraft.core.insights.TrackListening;
import io.github.joaccog.spoticraft.core.playback.AudioFile;
import io.github.joaccog.spoticraft.core.playback.AudioFormat;
import io.github.joaccog.spoticraft.core.playback.AudioOutput;
import io.github.joaccog.spoticraft.core.playback.AudioPipeline;
import io.github.joaccog.spoticraft.core.playback.DspChain;
import io.github.joaccog.spoticraft.core.playback.PcmSource;
import io.github.joaccog.spoticraft.core.playback.PlayModeStore;
import io.github.joaccog.spoticraft.core.playback.PlayModes;
import io.github.joaccog.spoticraft.core.playback.PlaybackProgress;
import io.github.joaccog.spoticraft.core.playback.PlaybackStream;
import io.github.joaccog.spoticraft.core.playback.Player;
import io.github.joaccog.spoticraft.core.playback.PlayerQueue;
import io.github.joaccog.spoticraft.core.playback.Repeat;
import io.github.joaccog.spoticraft.core.playback.SituationalMusic;
import io.github.joaccog.spoticraft.core.playback.TrackDecoder;
import io.github.joaccog.spoticraft.core.playback.TrackFilter;
import io.github.joaccog.spoticraft.core.playback.UpNext;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;

class LibraryStoreTest {
    private static final String SWEDEN = "minecraft:music/game/sweden";
    private static final String CAT = "minecraft:records/cat";

    private final ExecutorEventBus events = new ExecutorEventBus(Runnable::run, (event, failure) -> {
        throw new AssertionError("A handler failed on " + event, failure);
    });
    private final Tracks source = new Tracks(new ArrayList<>(List.of(SWEDEN)));
    private final Catalog catalog = new Catalog(Set.of(source), events);
    private final Player player =
            new Player(catalog, instantPipeline(), new SilentOutput(), events, InstantSource.system());
    private final PlayerQueue queue =
            new PlayerQueue(player, events, InstantSource.system(), new SavedModes(), TrackFilter.ALL);
    private final Playlists playlists = new Playlists(new SavedPlaylists(), events, InstantSource.system());
    private final Likes likes = new Likes(new SavedTracks(), events);
    private final NeverPlay neverPlay = new NeverPlay(new SavedTracks(), events);
    private final RecentlyPlayed recentlyPlayed =
            new RecentlyPlayed(new EmptyHistory(), events, InstantSource.system());
    private final ListeningStatistics statistics =
            new ListeningStatistics(new EmptyHistory(), catalog, events, InstantSource.system());
    private final SituationalMusic situational = new SituationalMusic(
            place -> catalog.playedAt(place).stream().map(Track::id).toList(), player, TrackFilter.ALL, events);
    private final GameMusicAdjustments adjustments =
            new GameMusicAdjustments(new SavedAdjustments(), catalog, playlists, events);
    private final LibraryStore store = new LibraryStore(
            catalog,
            player,
            queue,
            playlists,
            likes,
            neverPlay,
            recentlyPlayed,
            statistics,
            situational,
            adjustments,
            events);

    @Test
    void startsFromTheCatalogAsItIs() {
        catalog.refresh(Dataset.empty(), Placements.none());

        store.start();

        assertThat(titles(store.state())).containsExactly("Sweden");
        assertThat(store.state().playing()).isNull();
    }

    @Test
    void showsWhatTheListenerChangesInTheMusicOfAPlace() {
        Place survival = Place.Situation.SURVIVAL;
        store.start();

        store.dispatch(new LibraryIntent.LeaveOut(survival, SWEDEN));
        assertThat(store.state().adjustment(survival).leftOut()).containsExactly(SWEDEN);

        store.dispatch(new LibraryIntent.UsePlaylistHere(survival, "p1", PlaylistUse.ONLY));
        assertThat(store.state().adjustment(survival).playlistId()).isEqualTo("p1");

        store.dispatch(new LibraryIntent.BringBack(survival, SWEDEN));
        store.dispatch(new LibraryIntent.RemovePlaylistHere(survival));
        assertThat(store.state().adjustments()).isEmpty();

        store.dispatch(new LibraryIntent.LeaveOut(survival, SWEDEN));
        store.dispatch(new LibraryIntent.ResetPlace(survival));
        assertThat(store.state().adjustment(survival)).isEqualTo(PlaceAdjustment.NONE);
    }

    @Test
    void followsTheCatalogWhenItChanges() {
        store.start();
        assertThat(store.state().albums()).isEmpty();

        source.ids().add(CAT);
        catalog.refresh(Dataset.empty(), Placements.none());

        assertThat(titles(store.state())).containsExactly("Cat", "Sweden");
    }

    @Test
    void playsAndStopsWhatThePlayerAsksFor() {
        catalog.refresh(Dataset.empty(), Placements.none());
        store.start();

        store.dispatch(new LibraryIntent.PlayTrack(SWEDEN, List.of(SWEDEN, CAT)));
        assertThat(store.state().playing()).isEqualTo(SWEDEN);

        store.dispatch(new LibraryIntent.Stop());
        assertThat(store.state().playing()).isNull();
    }

    @Test
    void followsWhereThePlayerStandsInTheTrack() {
        catalog.refresh(Dataset.empty(), Placements.none());
        store.start();

        store.dispatch(new LibraryIntent.PlayTrack(SWEDEN, List.of(SWEDEN, CAT)));
        assertThat(store.state().progress()).isNotNull();
        assertThat(store.state().paused()).isFalse();

        store.dispatch(new LibraryIntent.TogglePause());
        assertThat(store.state().paused()).isTrue();

        store.dispatch(new LibraryIntent.TogglePause());
        assertThat(store.state().paused()).isFalse();

        store.dispatch(new LibraryIntent.Seek(Duration.ofMillis(250)));
        assertThat(store.state().progress())
                .extracting(PlaybackProgress::position)
                .isEqualTo(Duration.ofMillis(250));
    }

    @Test
    void goesThroughTheListTheTrackWasChosenFrom() {
        source.ids().add(CAT);
        catalog.refresh(Dataset.empty(), Placements.none());
        queue.start();
        store.start();

        store.dispatch(new LibraryIntent.PlayTrack(SWEDEN, List.of(SWEDEN, CAT)));
        store.dispatch(new LibraryIntent.Next());
        assertThat(store.state().playing()).isEqualTo(CAT);

        store.dispatch(new LibraryIntent.Previous());
        assertThat(store.state().playing()).isEqualTo(SWEDEN);
    }

    @Test
    void followsWhatPlaysNext() {
        source.ids().add(CAT);
        catalog.refresh(Dataset.empty(), Placements.none());
        store.start();

        store.dispatch(new LibraryIntent.PlayTrack(SWEDEN, List.of(SWEDEN, CAT)));
        queue.add(SWEDEN);

        assertThat(store.state().upNext()).isEqualTo(new UpNext(List.of(SWEDEN), List.of(CAT)));
    }

    @Test
    void queuesTracksWhereAsked() {
        store.start();

        store.dispatch(new LibraryIntent.AddToQueue(SWEDEN));
        store.dispatch(new LibraryIntent.PlayNext(CAT));

        assertThat(store.state().upNext().queued()).containsExactly(CAT, SWEDEN);
    }

    @Test
    void reordersAndTrimsTheQueueWhenAsked() {
        store.start();
        queue.add(SWEDEN);
        queue.add(CAT);
        queue.add(SWEDEN);

        store.dispatch(new LibraryIntent.MoveQueued(1, 2, CAT));
        store.dispatch(new LibraryIntent.RemoveQueued(0, SWEDEN));

        assertThat(store.state().upNext().queued()).containsExactly(SWEDEN, CAT);
    }

    @Test
    void jumpsToWhatPlaysNextWhenAsked() {
        source.ids().add(CAT);
        catalog.refresh(Dataset.empty(), Placements.none());
        store.start();
        store.dispatch(new LibraryIntent.PlayTrack(SWEDEN, List.of(SWEDEN, CAT)));
        queue.add(SWEDEN);

        store.dispatch(new LibraryIntent.JumpAhead(1, CAT));
        assertThat(store.state().playing()).isEqualTo(CAT);

        store.dispatch(new LibraryIntent.JumpToQueued(0, SWEDEN));
        assertThat(store.state().playing()).isEqualTo(SWEDEN);
        assertThat(store.state().upNext().queued()).isEmpty();
    }

    @Test
    void changesTheModesWhenAsked() {
        store.start();

        store.dispatch(new LibraryIntent.ToggleShuffle());
        store.dispatch(new LibraryIntent.CycleRepeat());
        store.dispatch(new LibraryIntent.CycleRepeat());

        assertThat(store.state().modes()).isEqualTo(new PlayModes(true, Repeat.ONE));
    }

    @Test
    void startsWithTheSavedModes() {
        SavedModes saved = new SavedModes();
        saved.save(new PlayModes(true, Repeat.ALL));
        PlayerQueue queue = new PlayerQueue(player, events, InstantSource.system(), saved, TrackFilter.ALL);
        queue.start();
        LibraryStore store = new LibraryStore(
                catalog,
                player,
                queue,
                playlists,
                likes,
                neverPlay,
                recentlyPlayed,
                statistics,
                situational,
                adjustments,
                events);

        store.start();

        assertThat(store.state().modes()).isEqualTo(new PlayModes(true, Repeat.ALL));
    }

    @Test
    void keepsTheNewTrackWhenOneReplacesAnother() {
        source.ids().add(CAT);
        catalog.refresh(Dataset.empty(), Placements.none());
        store.start();

        store.dispatch(new LibraryIntent.PlayTrack(SWEDEN, List.of(SWEDEN, CAT)));
        store.dispatch(new LibraryIntent.PlayTrack(CAT, List.of(SWEDEN, CAT)));

        assertThat(store.state().playing()).isEqualTo(CAT);
    }

    @Test
    void followsThePlaylists() {
        store.start();

        Playlist made = playlists.create("Building");

        assertThat(store.state().playlists()).containsExactly(made);
        assertThat(store.state().playlist(made.id())).contains(made);
    }

    @Test
    void followsTheLikesAndTheNeverPlayList() {
        store.start();

        likes.like(SWEDEN);
        neverPlay.block(CAT);

        assertThat(store.state().likes(SWEDEN)).isTrue();
        assertThat(store.state().liked()).containsExactly(SWEDEN);
        assertThat(store.state().blocks(CAT)).isTrue();
        assertThat(store.state().blocks(SWEDEN)).isFalse();
    }

    @Test
    void followsTheTracksPlayedLately() throws IOException {
        catalog.refresh(Dataset.empty(), Placements.none());
        recentlyPlayed.start();
        store.start();

        store.dispatch(new LibraryIntent.PlayTrack(SWEDEN, List.of(SWEDEN)));

        assertThat(store.state().recent()).extracting(RecentTrack::trackId).containsExactly(SWEDEN);
    }

    @Test
    void showsTheStatisticsOfThePeriodAskedFor() {
        statistics.start();
        store.start();

        store.dispatch(new LibraryIntent.ShowStats(StatsPeriod.ALL_TIME));

        assertThat(store.state().statsPeriod()).isEqualTo(StatsPeriod.ALL_TIME);
        assertThat(store.state().stats().period()).isEqualTo(StatsPeriod.ALL_TIME);
    }

    @Test
    void likesAndOrdersTracksWhenAsked() {
        store.start();

        store.dispatch(new LibraryIntent.Like(SWEDEN));
        store.dispatch(new LibraryIntent.Like(CAT));
        store.dispatch(new LibraryIntent.MoveLiked(0, 1, CAT));
        assertThat(store.state().liked()).containsExactly(SWEDEN, CAT);

        store.dispatch(new LibraryIntent.Unlike(SWEDEN));
        assertThat(store.state().liked()).containsExactly(CAT);
    }

    @Test
    void leavesATrackAsItIsBlockedAndLetsItPlayAgainWhenAsked() {
        source.ids().add(CAT);
        catalog.refresh(Dataset.empty(), Placements.none());
        store.start();
        store.dispatch(new LibraryIntent.PlayTrack(CAT, List.of(CAT, SWEDEN)));

        store.dispatch(new LibraryIntent.Block(CAT));
        assertThat(store.state().blocks(CAT)).isTrue();
        assertThat(store.state().playing()).isEqualTo(SWEDEN);

        store.dispatch(new LibraryIntent.Block(SWEDEN));
        assertThat(store.state().playing()).isNull();

        store.dispatch(new LibraryIntent.Allow(CAT));
        assertThat(store.state().blocks(CAT)).isFalse();
    }

    @Test
    void makesAPlaylistWithItsFirstTracksAndTellsItsId() {
        store.start();
        List<String> told = new ArrayList<>();

        store.dispatch(new LibraryIntent.CreatePlaylist("Building", List.of(SWEDEN), told::add));

        assertThat(store.state().playlists()).singleElement().satisfies(made -> {
            assertThat(made.name()).isEqualTo("Building");
            assertThat(made.tracks()).containsExactly(SWEDEN);
            assertThat(told).containsExactly(made.id());
        });
    }

    @Test
    void editsAPlaylistWhenAsked() {
        store.start();
        String id = created("Building");

        store.dispatch(new LibraryIntent.AddToPlaylist(id, SWEDEN));
        store.dispatch(new LibraryIntent.AddToPlaylist(id, CAT));
        store.dispatch(new LibraryIntent.MovePlaylistTrack(id, 1, 0, CAT));
        store.dispatch(new LibraryIntent.RemoveFromPlaylist(id, 1, SWEDEN));
        store.dispatch(new LibraryIntent.RenamePlaylist(id, "Night"));

        assertThat(store.state().playlist(id)).map(Playlist::name).contains("Night");
        assertThat(store.state().playlist(id)).map(Playlist::tracks).contains(List.of(CAT));
    }

    @Test
    void sortsMovesAndDeletesPlaylistsWhenAsked() {
        store.start();
        String building = created("Building");
        String nether = created("Nether");

        store.dispatch(new LibraryIntent.SortPlaylists(PlaylistSort.CUSTOM));
        store.dispatch(new LibraryIntent.MovePlaylist(
                0, 1, store.state().playlists().getFirst().id()));
        List<String> moved =
                store.state().playlists().stream().map(Playlist::id).toList();
        store.dispatch(new LibraryIntent.DeletePlaylist(building));

        assertThat(moved).hasSize(2).containsExactlyInAnyOrder(building, nether);
        assertThat(store.state().playlistSort()).isEqualTo(PlaylistSort.CUSTOM);
        assertThat(store.state().playlists()).extracting(Playlist::id).containsExactly(nether);
    }

    @Test
    void playsAListFromAPlaceWhenAsked() {
        source.ids().add(CAT);
        catalog.refresh(Dataset.empty(), Placements.none());
        store.start();

        store.dispatch(new LibraryIntent.PlayFrom(List.of(SWEDEN, CAT, SWEDEN), 2));
        assertThat(store.state().upNext().listed()).isEmpty();

        store.dispatch(new LibraryIntent.PlayAll(List.of(CAT, SWEDEN)));
        assertThat(store.state().playing()).isEqualTo(CAT);
    }

    private String created(String name) {
        List<String> told = new ArrayList<>();
        store.dispatch(new LibraryIntent.CreatePlaylist(name, List.of(), told::add));
        return told.getFirst();
    }

    private static List<String> titles(LibraryState state) {
        return state.albums().stream()
                .map(AlbumGroup::tracks)
                .flatMap(List::stream)
                .map(Track::title)
                .toList();
    }

    /** Opens every track at once on the calling thread, as a second of silence. */
    private static AudioPipeline instantPipeline() {
        TrackDecoder silence = new TrackDecoder() {
            @Override
            public String format() {
                return "test";
            }

            @Override
            public PcmSource decode(InputStream content) {
                return new PcmSource() {
                    private boolean done;

                    @Override
                    public AudioFormat format() {
                        return new AudioFormat(8000, 1);
                    }

                    @Override
                    public int read(float[] samples, int offset, int length) {
                        if (done) {
                            return -1;
                        }
                        done = true;
                        return Math.min(length, 8000);
                    }

                    @Override
                    public void close() {}
                };
            }
        };
        return new AudioPipeline(
                Set.of(trackId -> Optional.of(new AudioFile("test", new ByteArrayInputStream(new byte[0])))),
                Set.of(silence),
                new DspChain(Set.of()),
                Runnable::run);
    }

    private static final class SilentOutput implements AudioOutput {
        @Override
        public CompletableFuture<Void> start(Track track, PlaybackStream stream) {
            return new CompletableFuture<>();
        }

        @Override
        public void stop() {}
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

    private static final class EmptyHistory implements ListeningHistory {
        @Override
        public void record(Listen listen) {}

        @Override
        public List<Listen> recent(int limit) {
            return List.of();
        }

        @Override
        public List<RecentTrack> recentTracks(int limit) {
            return List.of();
        }

        @Override
        public List<TrackListening> listeningSince(Instant since) {
            return List.of();
        }
    }

    private static final class SavedTracks implements TrackListStore {
        private List<String> saved = List.of();

        @Override
        public List<String> load() {
            return saved;
        }

        @Override
        public void save(List<String> trackIds) {
            saved = List.copyOf(trackIds);
        }
    }

    private static final class SavedPlaylists implements PlaylistStore {
        private final List<Playlist> saved = new ArrayList<>();
        private PlaylistOrder order = PlaylistOrder.DEFAULT;

        @Override
        public List<Playlist> load() {
            return List.copyOf(saved);
        }

        @Override
        public void save(Playlist playlist) {
            delete(playlist.id());
            saved.add(playlist);
        }

        @Override
        public void delete(String id) {
            saved.removeIf(playlist -> playlist.id().equals(id));
        }

        @Override
        public PlaylistOrder loadOrder() {
            return order;
        }

        @Override
        public void saveOrder(PlaylistOrder order) {
            this.order = order;
        }
    }

    private static final class SavedModes implements PlayModeStore {
        private PlayModes modes = PlayModes.DEFAULT;

        @Override
        public PlayModes load() {
            return modes;
        }

        @Override
        public void save(PlayModes modes) {
            this.modes = modes;
        }
    }

    private static final class SavedAdjustments implements GameMusicStore {
        private Map<Place, PlaceAdjustment> saved = Map.of();

        @Override
        public Map<Place, PlaceAdjustment> load() {
            return saved;
        }

        @Override
        public void save(Map<Place, PlaceAdjustment> adjustments) {
            saved = Map.copyOf(adjustments);
        }
    }
}
