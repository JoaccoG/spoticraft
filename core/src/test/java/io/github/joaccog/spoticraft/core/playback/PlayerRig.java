package io.github.joaccog.spoticraft.core.playback;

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
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import org.jspecify.annotations.Nullable;

/**
 * A {@link Player} over test doubles: tracks whose audio is a short stereo ramp, an audio thread and a clock that move
 * only when the test asks, and an output that plays nothing. The track whose ID ends in {@code silent} has no audio,
 * the one that ends in {@code broken} breaks halfway, and the decoder of the one that ends in {@code unknown} cannot
 * tell its length, so its position goes on with the clock. Everything the player announces lands in {@link #published}.
 */
final class PlayerRig {
    static final AudioFormat STEREO = new AudioFormat(44100, 2);
    static final Instant START = Instant.parse("2026-11-04T23:00:00Z");

    final ManualExecutor worker = new ManualExecutor();
    final ExecutorEventBus events = new ExecutorEventBus(Runnable::run, (event, failure) -> {
        throw new AssertionError("A handler failed on " + event, failure);
    });
    final List<Event> published = new ArrayList<>();
    final FakeOutput output = new FakeOutput();
    final FakeClock clock = new FakeClock();
    final Catalog catalog;
    final Player player;

    PlayerRig(String... trackIds) {
        catalog = new Catalog(Set.of(new Tracks(List.of(trackIds))), events);
        AudioPipeline pipeline = new AudioPipeline(
                Set.of(trackId -> trackId.endsWith("silent") ? Optional.empty() : Optional.of(file(trackId))),
                Set.of(
                        new RampDecoder("ramp", -1, true),
                        new RampDecoder("broken", 500, true),
                        new RampDecoder("unknown", -1, false)),
                new DspChain(Set.of()),
                worker);
        player = new Player(catalog, pipeline, output, events, clock);
        catalog.refresh(Dataset.empty(), Placements.none());
        events.subscribe(PlaybackEvent.class, Runnable::run, published::add);
        events.subscribe(TransportEvent.class, Runnable::run, published::add);
    }

    /** Has the game play tracks at the place of a sound event, and nowhere else. */
    void placeAt(String soundEvent, String... trackIds) {
        List<Placements.SoundEntry> entries = Arrays.stream(trackIds)
                .<Placements.SoundEntry>map(Placements.SoundEntry.File::new)
                .toList();
        catalog.refresh(
                Dataset.empty(),
                Placements.builder().event(soundEvent, false, entries).build());
    }

    private static AudioFile file(String trackId) {
        String format = trackId.endsWith("broken") ? "broken" : trackId.endsWith("unknown") ? "unknown" : "ramp";
        return new AudioFile(format, new ByteArrayInputStream(new byte[0]));
    }

    /** A clock that moves only when the test moves it. */
    static final class FakeClock implements InstantSource {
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
    static final class ManualExecutor implements Executor {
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

    /**
     * Decodes every file of its format to a short ramp, which fails at {@code failAt} unless it is negative, and which
     * tells its length when {@code knowsLength}.
     */
    private record RampDecoder(String format, int failAt, boolean knowsLength) implements TrackDecoder {
        @Override
        public PcmSource decode(InputStream content) {
            RampSource ramp = new RampSource(STEREO, 1000, failAt);
            return knowsLength
                    ? ramp
                    : new PcmSource() {
                        @Override
                        public AudioFormat format() {
                            return ramp.format();
                        }

                        @Override
                        public int read(float[] samples, int offset, int length) throws IOException {
                            return ramp.read(samples, offset, length);
                        }

                        @Override
                        public void close() {
                            ramp.close();
                        }
                    };
        }
    }

    /** Plays nothing, and reads a stream to its end only when the test asks. */
    static final class FakeOutput implements AudioOutput {
        final List<String> started = new ArrayList<>();
        int stops;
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
