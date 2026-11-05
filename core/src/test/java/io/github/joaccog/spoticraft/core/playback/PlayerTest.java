package io.github.joaccog.spoticraft.core.playback;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.api.event.Event;
import io.github.joaccog.spoticraft.api.source.SourceTrack;
import io.github.joaccog.spoticraft.api.source.TrackSource;
import io.github.joaccog.spoticraft.core.catalog.Catalog;
import io.github.joaccog.spoticraft.core.catalog.Dataset;
import io.github.joaccog.spoticraft.core.catalog.Placements;
import io.github.joaccog.spoticraft.core.catalog.Track;
import io.github.joaccog.spoticraft.core.event.ExecutorEventBus;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PlayerTest {
    private static final String SWEDEN = "minecraft:music/game/sweden";
    private static final String CAT = "minecraft:records/cat";
    private static final String SILENT = "minecraft:music/game/silent";
    private static final String BROKEN = "minecraft:music/game/broken";
    private static final AudioFormat STEREO = new AudioFormat(44100, 2);
    private static final Instant START = Instant.parse("2026-11-04T23:00:00Z");

    private final ManualExecutor worker = new ManualExecutor();
    private final ExecutorEventBus events = new ExecutorEventBus(Runnable::run, (event, failure) -> {
        throw new AssertionError("A handler failed on " + event, failure);
    });
    private final List<Event> published = new ArrayList<>();
    private final FakeOutput output = new FakeOutput();
    private final Catalog catalog = new Catalog(Set.of(new Tracks(List.of(SWEDEN, CAT, SILENT, BROKEN))), events);
    private final AudioPipeline pipeline = new AudioPipeline(
            Set.of(trackId -> trackId.equals(SILENT) ? Optional.empty() : Optional.of(file(trackId))),
            Set.of(new RampDecoder("ramp", -1), new RampDecoder("broken", 500)),
            new DspChain(Set.of()),
            worker);
    private final FakeClock clock = new FakeClock();
    private final Player player = new Player(catalog, pipeline, output, events, clock);

    @BeforeEach
    void setUp() {
        catalog.refresh(Dataset.empty(), Placements.none());
        events.subscribe(PlaybackEvent.class, Runnable::run, published::add);
        events.subscribe(TransportEvent.class, Runnable::run, published::add);
    }

    @Test
    void playsATrackOfTheCatalog() {
        assertThat(player.play(SWEDEN)).isTrue();
        worker.runAll();

        assertThat(output.started).containsExactly(SWEDEN);
        assertThat(player.playing()).map(Track::id).contains(SWEDEN);
        assertThat(published).containsExactly(new PlaybackStarted(SWEDEN, "Sweden"));
    }

    @Test
    void tellsWhereItStandsInTheTrack() {
        player.play(SWEDEN);
        worker.runAll();
        clock.advance(Duration.ofMillis(5));

        PlaybackProgress progress = player.progress().orElseThrow();

        assertThat(progress.trackId()).isEqualTo(SWEDEN);
        assertThat(progress.playing()).isTrue();
        assertThat(progress.length()).isEqualTo(STEREO.duration(500));
        assertThat(progress.positionAt(clock.instant())).isEqualTo(Duration.ofMillis(5));
        assertThat(progress.positionAt(clock.instant().plusSeconds(60)))
                .as("never past the end")
                .isEqualTo(STEREO.duration(500));
    }

    @Test
    void standsStillAtTheStartWhileTheTrackOpens() {
        player.play(SWEDEN);
        clock.advance(Duration.ofSeconds(1));

        PlaybackProgress progress = player.progress().orElseThrow();

        assertThat(progress.playing()).isFalse();
        assertThat(progress.positionAt(clock.instant())).isZero();
        assertThat(player.playing()).map(Track::id).contains(SWEDEN);
    }

    @Test
    void holdsNoProgressWithoutATrack() {
        assertThat(player.progress()).isEmpty();
    }

    @Test
    void pausesWhereTheTrackIs() throws IOException {
        player.play(SWEDEN);
        worker.runAll();
        PlaybackStream stream = output.stream();
        clock.advance(Duration.ofMillis(4));

        assertThat(player.pause()).isTrue();
        clock.advance(Duration.ofSeconds(30));

        PlaybackProgress progress = player.progress().orElseThrow();
        assertThat(progress.paused()).isTrue();
        assertThat(progress.playing()).isFalse();
        assertThat(progress.positionAt(clock.instant())).isEqualTo(Duration.ofMillis(4));
        assertThat(stream.read(new float[2], 0, 2)).as("the stream is let go").isEqualTo(-1);
        assertThat(output.stops).isEqualTo(1);
        assertThat(player.playing()).as("still held").map(Track::id).contains(SWEDEN);
        assertThat(published).endsWith(new PlaybackPaused(SWEDEN, Duration.ofMillis(4)));
        assertThat(player.pause()).as("already paused").isFalse();
    }

    @Test
    void resumesFromWhereItPaused() throws IOException {
        player.play(SWEDEN);
        worker.runAll();
        clock.advance(Duration.ofMillis(4));
        player.pause();

        assertThat(player.resume()).isTrue();
        worker.runAll();

        Duration resumedAt = STEREO.duration(STEREO.frames(Duration.ofMillis(4)));
        float[] first = new float[2];
        output.stream().read(first, 0, 2);
        assertThat(first).containsExactly(352, 353);
        assertThat(output.started).containsExactly(SWEDEN, SWEDEN);
        assertThat(player.progress().orElseThrow().playing()).isTrue();
        assertThat(published)
                .containsExactly(
                        new PlaybackStarted(SWEDEN, "Sweden"),
                        new PlaybackPaused(SWEDEN, Duration.ofMillis(4)),
                        new PlaybackResumed(SWEDEN, resumedAt));
        assertThat(player.resume()).as("already playing").isFalse();
    }

    @Test
    void startsAPausedTrackThatHadNotOpenedYetOnResume() {
        player.play(SWEDEN);
        player.pause();
        worker.runAll();

        assertThat(output.started).isEmpty();
        assertThat(published).isEmpty();

        player.resume();
        worker.runAll();

        assertThat(output.started).containsExactly(SWEDEN);
        assertThat(published).containsExactly(new PlaybackStarted(SWEDEN, "Sweden"));
    }

    @Test
    void seeksWithinThePlayingTrack() throws IOException {
        player.play(SWEDEN);
        worker.runAll();
        Duration target = STEREO.duration(300);

        assertThat(player.seek(target)).isTrue();
        worker.runAll();

        float[] first = new float[2];
        output.stream().read(first, 0, 2);
        assertThat(first).containsExactly(600, 601);
        assertThat(player.progress().orElseThrow().positionAt(clock.instant())).isEqualTo(target);
        assertThat(published)
                .containsExactly(new PlaybackStarted(SWEDEN, "Sweden"), new PlaybackSeeked(SWEDEN, target));
    }

    @Test
    void seeksAPausedTrackAndLeavesItPaused() {
        player.play(SWEDEN);
        worker.runAll();
        player.pause();

        player.seek(STEREO.duration(300));
        worker.runAll();

        assertThat(output.started).containsExactly(SWEDEN);
        assertThat(player.progress().orElseThrow().paused()).isTrue();
        assertThat(published).endsWith(new PlaybackSeeked(SWEDEN, STEREO.duration(300)));

        player.resume();
        worker.runAll();

        assertThat(published).endsWith(new PlaybackResumed(SWEDEN, STEREO.duration(300)));
    }

    @Test
    void seeksNoFurtherThanTheEnd() {
        player.play(SWEDEN);
        worker.runAll();

        player.seek(Duration.ofHours(1));

        assertThat(player.progress().orElseThrow().positionAt(clock.instant())).isEqualTo(STEREO.duration(500));
    }

    @Test
    void seeksNothingWithoutATrack() {
        assertThat(player.seek(Duration.ofSeconds(1))).isFalse();
    }

    @Test
    void stopsAPausedTrack() {
        player.play(SWEDEN);
        worker.runAll();
        player.pause();

        assertThat(player.stop()).isTrue();

        assertThat(player.playing()).isEmpty();
        assertThat(published).endsWith(new PlaybackEnded(SWEDEN, PlaybackEnded.Reason.STOPPED));
    }

    @Test
    void announcesWhenATrackPlaysToItsEnd() throws IOException {
        player.play(SWEDEN);
        worker.runAll();

        output.drain();

        assertThat(player.playing()).isEmpty();
        assertThat(published)
                .containsExactly(
                        new PlaybackStarted(SWEDEN, "Sweden"),
                        new PlaybackEnded(SWEDEN, PlaybackEnded.Reason.FINISHED));
    }

    @Test
    void waitsUntilTheReadAudioIsHeard() {
        player.play(SWEDEN);
        worker.runAll();

        output.read();

        assertThat(player.playing()).map(Track::id).contains(SWEDEN);
        assertThat(published).containsExactly(new PlaybackStarted(SWEDEN, "Sweden"));
    }

    @Test
    void replacesTheTrackThatIsPlaying() throws IOException {
        player.play(SWEDEN);
        worker.runAll();
        PlaybackStream sweden = output.stream();

        player.play(CAT);
        worker.runAll();

        assertThat(sweden.read(new float[2], 0, 2))
                .as("the replaced stream is closed")
                .isEqualTo(-1);
        assertThat(output.started).containsExactly(SWEDEN, CAT);
        assertThat(published)
                .containsExactly(
                        new PlaybackStarted(SWEDEN, "Sweden"),
                        new PlaybackEnded(SWEDEN, PlaybackEnded.Reason.STOPPED),
                        new PlaybackStarted(CAT, "Cat"));
    }

    @Test
    void forgetsATrackThatFinishesOpeningAfterAnotherReplacedIt() {
        player.play(SWEDEN);
        player.play(CAT);
        worker.runAll();

        assertThat(output.started).containsExactly(CAT);
        assertThat(published).containsExactly(new PlaybackStarted(CAT, "Cat"));
    }

    @Test
    void stopsTheTrack() {
        player.play(SWEDEN);
        worker.runAll();

        assertThat(player.stop()).isTrue();
        assertThat(player.stop()).isFalse();

        assertThat(output.stops).isEqualTo(1);
        assertThat(player.playing()).isEmpty();
        assertThat(published).endsWith(new PlaybackEnded(SWEDEN, PlaybackEnded.Reason.STOPPED));
    }

    @Test
    void refusesTracksOutsideTheCatalog() {
        assertThat(player.play("minecraft:records/unknown")).isFalse();
        worker.runAll();

        assertThat(output.started).isEmpty();
        assertThat(published).isEmpty();
    }

    @Test
    void reportsATrackWhoseAudioItCannotFind() {
        player.play(SILENT);
        worker.runAll();

        assertThat(player.playing()).isEmpty();
        assertThat(published).containsExactly(new PlaybackFailed(SILENT, "No audio found for " + SILENT));
    }

    @Test
    void reportsATrackThatBreaksHalfway() {
        player.play(BROKEN);
        worker.runAll();

        assertThat(output.drain()).isEqualTo("Corrupt frame at 500");
        assertThat(player.playing()).isEmpty();
        assertThat(published)
                .containsExactly(
                        new PlaybackStarted(BROKEN, "Broken"), new PlaybackFailed(BROKEN, "Corrupt frame at 500"));
    }

    private static AudioFile file(String trackId) {
        return new AudioFile(trackId.equals(BROKEN) ? "broken" : "ramp", new ByteArrayInputStream(new byte[0]));
    }

    /** A clock that moves only when the test moves it. */
    private static final class FakeClock implements InstantSource {
        private Instant now = START;

        @Override
        public Instant instant() {
            return now;
        }

        void advance(Duration duration) {
            now = now.plus(duration);
        }
    }

    /** Runs tasks only when the test asks, so it decides what happens while a track opens. */
    private static final class ManualExecutor implements Executor {
        private final Queue<Runnable> tasks = new ArrayDeque<>();

        @Override
        public void execute(Runnable task) {
            tasks.add(task);
        }

        void runAll() {
            Runnable task;
            while ((task = tasks.poll()) != null) {
                task.run();
            }
        }
    }

    /** Decodes every file of its format to a short ramp, which fails at {@code failAt} unless it is negative. */
    private record RampDecoder(String format, int failAt) implements TrackDecoder {
        @Override
        public PcmSource decode(InputStream content) {
            return new RampSource(STEREO, 1000, failAt);
        }
    }

    /** Plays nothing, and reads a stream to its end only when the test asks. */
    private static final class FakeOutput implements AudioOutput {
        private final List<String> started = new ArrayList<>();
        private int stops;
        private @Nullable PlaybackStream stream;
        private CompletableFuture<Void> heard = new CompletableFuture<>();

        @Override
        public CompletableFuture<Void> start(Track track, PlaybackStream stream) {
            started.add(track.id());
            this.stream = stream;
            this.heard = new CompletableFuture<>();
            return heard;
        }

        @Override
        public void stop() {
            stops++;
        }

        PlaybackStream stream() {
            if (stream == null) {
                throw new AssertionError("Nothing started");
            }
            return stream;
        }

        /**
         * Reads the stream like the sound engine, and returns the problem that stopped it, if any. The read samples
         * are still to be heard.
         */
        @Nullable
        String read() {
            float[] samples = new float[256];
            try {
                int read;
                do {
                    read = stream().read(samples, 0, samples.length);
                } while (read >= 0);
                return null;
            } catch (IOException e) {
                return e.getMessage();
            }
        }

        /** Reads the stream to its end and plays it out. */
        @Nullable
        String drain() {
            String problem = read();
            heard.complete(null);
            return problem;
        }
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
