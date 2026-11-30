package io.github.joaccog.spoticraft.core.insights;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.api.event.Event;
import io.github.joaccog.spoticraft.core.event.ExecutorEventBus;
import io.github.joaccog.spoticraft.core.playback.PlaybackEnded;
import io.github.joaccog.spoticraft.core.playback.PlaybackFailed;
import io.github.joaccog.spoticraft.core.playback.PlaybackPaused;
import io.github.joaccog.spoticraft.core.playback.PlaybackResumed;
import io.github.joaccog.spoticraft.core.playback.PlaybackSeeked;
import io.github.joaccog.spoticraft.core.playback.PlaybackStarted;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HistoryRecorderTest {
    private static final String SWEDEN = "minecraft:music/game/sweden";
    private static final String CAT = "minecraft:records/cat";
    private static final Instant START = Instant.parse("2026-11-02T22:00:00Z");

    private final List<Throwable> failures = new ArrayList<>();
    private final ExecutorEventBus events =
            new ExecutorEventBus(Runnable::run, (event, failure) -> failures.add(failure));
    private final FakeHistory history = new FakeHistory();
    private final FakeClock clock = new FakeClock();
    private final HistoryRecorder recorder = new HistoryRecorder(events, history, clock);

    @BeforeEach
    void start() {
        recorder.start();
    }

    @Test
    void announcesEachListenItSaves() {
        List<ListenRecorded> told = new ArrayList<>();
        events.subscribe(ListenRecorded.class, Runnable::run, told::add);
        publish(new PlaybackStarted(SWEDEN, "Sweden"));
        clock.advance(Duration.ofSeconds(215));

        publish(new PlaybackEnded(SWEDEN, PlaybackEnded.Reason.FINISHED));

        assertThat(told)
                .containsExactly(new ListenRecorded(
                        new Listen(SWEDEN, START, Duration.ofSeconds(215), Listen.Outcome.FINISHED)));
    }

    @Test
    void recordsATrackThatPlaysToItsEnd() {
        publish(new PlaybackStarted(SWEDEN, "Sweden"));
        clock.advance(Duration.ofSeconds(215));
        publish(new PlaybackEnded(SWEDEN, PlaybackEnded.Reason.FINISHED));

        assertThat(history.listens)
                .containsExactly(new Listen(SWEDEN, START, Duration.ofSeconds(215), Listen.Outcome.FINISHED));
    }

    @Test
    void recordsATrackThatAnotherReplacedAsStopped() {
        publish(new PlaybackStarted(SWEDEN, "Sweden"));
        clock.advance(Duration.ofSeconds(40));
        publish(new PlaybackEnded(SWEDEN, PlaybackEnded.Reason.STOPPED));
        publish(new PlaybackStarted(CAT, "Cat"));
        clock.advance(Duration.ofSeconds(185));
        publish(new PlaybackEnded(CAT, PlaybackEnded.Reason.FINISHED));

        assertThat(history.listens)
                .containsExactly(
                        new Listen(SWEDEN, START, Duration.ofSeconds(40), Listen.Outcome.STOPPED),
                        new Listen(CAT, START.plusSeconds(40), Duration.ofSeconds(185), Listen.Outcome.FINISHED));
    }

    @Test
    void recordsATrackThatBrokeHalfwayAsFailed() {
        publish(new PlaybackStarted(SWEDEN, "Sweden"));
        clock.advance(Duration.ofSeconds(12));
        publish(new PlaybackFailed(SWEDEN, "Corrupt frame"));

        assertThat(history.listens)
                .containsExactly(new Listen(SWEDEN, START, Duration.ofSeconds(12), Listen.Outcome.FAILED));
    }

    @Test
    void leavesThePausedTimeOutOfTheListen() {
        publish(new PlaybackStarted(SWEDEN, "Sweden"));
        clock.advance(Duration.ofSeconds(10));
        publish(new PlaybackPaused(SWEDEN, Duration.ofSeconds(10)));
        clock.advance(Duration.ofMinutes(3));
        publish(new PlaybackResumed(SWEDEN, Duration.ofSeconds(10)));
        clock.advance(Duration.ofSeconds(5));
        publish(new PlaybackSeeked(SWEDEN, Duration.ofSeconds(90)));
        clock.advance(Duration.ofSeconds(20));
        publish(new PlaybackEnded(SWEDEN, PlaybackEnded.Reason.FINISHED));

        assertThat(history.listens)
                .containsExactly(new Listen(SWEDEN, START, Duration.ofSeconds(35), Listen.Outcome.FINISHED));
    }

    @Test
    void endsAListenThatWasStoppedWhilePaused() {
        publish(new PlaybackStarted(SWEDEN, "Sweden"));
        clock.advance(Duration.ofSeconds(10));
        publish(new PlaybackPaused(SWEDEN, Duration.ofSeconds(10)));
        clock.advance(Duration.ofMinutes(3));
        publish(new PlaybackEnded(SWEDEN, PlaybackEnded.Reason.STOPPED));

        assertThat(history.listens)
                .containsExactly(new Listen(SWEDEN, START, Duration.ofSeconds(10), Listen.Outcome.STOPPED));
    }

    @Test
    void ignoresATrackThatNeverStarted() {
        publish(new PlaybackFailed(SWEDEN, "No audio found"));
        publish(new PlaybackEnded(CAT, PlaybackEnded.Reason.STOPPED));

        assertThat(history.listens).isEmpty();
    }

    @Test
    void savesTheTrackStillPlayingWhenItStops() throws IOException {
        publish(new PlaybackStarted(SWEDEN, "Sweden"));
        clock.advance(Duration.ofSeconds(30));

        recorder.stop();
        publish(new PlaybackEnded(SWEDEN, PlaybackEnded.Reason.STOPPED));

        assertThat(history.listens)
                .containsExactly(new Listen(SWEDEN, START, Duration.ofSeconds(30), Listen.Outcome.STOPPED));
    }

    @Test
    void savesNothingWhenItStopsWithNothingPlaying() throws IOException {
        publish(new PlaybackStarted(SWEDEN, "Sweden"));
        publish(new PlaybackEnded(SWEDEN, PlaybackEnded.Reason.FINISHED));

        recorder.stop();

        assertThat(history.listens).hasSize(1);
    }

    @Test
    void reportsAListenItCannotSave() {
        history.broken = true;

        publish(new PlaybackStarted(SWEDEN, "Sweden"));
        publish(new PlaybackEnded(SWEDEN, PlaybackEnded.Reason.FINISHED));

        assertThat(failures)
                .singleElement()
                .satisfies(failure -> assertThat(failure).hasMessage("Could not save the listen of " + SWEDEN));
    }

    private void publish(Event event) {
        events.publish(event);
    }

    private static final class FakeHistory implements ListeningHistory {
        @Override
        public void clear() {}

        private final List<Listen> listens = new ArrayList<>();
        private boolean broken;

        @Override
        public void record(Listen listen) throws IOException {
            if (broken) {
                throw new IOException("Disk full");
            }
            listens.add(listen);
        }

        @Override
        public List<Listen> recent(int limit) {
            return listens.reversed().stream().limit(limit).toList();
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
}
