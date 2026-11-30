package io.github.joaccog.spoticraft.infra.insights;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.core.insights.Listen;
import io.github.joaccog.spoticraft.core.insights.RecentTrack;
import io.github.joaccog.spoticraft.core.insights.TrackListening;
import io.github.joaccog.spoticraft.infra.storage.LibraryDatabase;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SqliteListeningHistoryTest {
    private static final Instant NIGHT = Instant.parse("2026-11-02T23:00:00Z");
    private static final Listen SWEDEN =
            new Listen("minecraft:music/game/sweden", NIGHT, Duration.ofMillis(215_123), Listen.Outcome.FINISHED);
    private static final Listen CAT =
            new Listen("minecraft:records/cat", NIGHT.plusSeconds(300), Duration.ofSeconds(12), Listen.Outcome.STOPPED);
    private static final Listen PIGSTEP =
            new Listen("minecraft:records/pigstep", NIGHT.plusSeconds(600), Duration.ZERO, Listen.Outcome.FAILED);

    @TempDir
    Path folder;

    @Test
    void keepsEveryListenAndListsTheLatestFirst() throws IOException {
        try (LibraryDatabase library = new LibraryDatabase(() -> folder)) {
            SqliteListeningHistory history = new SqliteListeningHistory(library);

            history.record(SWEDEN);
            history.record(PIGSTEP);
            history.record(CAT);

            assertThat(history.recent(10)).containsExactly(PIGSTEP, CAT, SWEDEN);
            assertThat(history.recent(1)).containsExactly(PIGSTEP);
        }
    }

    @Test
    void forgetsEveryListenWhenCleared() throws IOException {
        try (LibraryDatabase library = new LibraryDatabase(() -> folder)) {
            SqliteListeningHistory history = new SqliteListeningHistory(library);
            history.record(SWEDEN);
            history.record(CAT);

            history.clear();

            assertThat(history.recent(10)).isEmpty();
            assertThat(history.recentTracks(10)).isEmpty();
        }
    }

    @Test
    void keepsTheHistoryInTheLibraryFile() throws IOException {
        try (LibraryDatabase library = new LibraryDatabase(() -> folder)) {
            new SqliteListeningHistory(library).record(SWEDEN);
        }

        try (LibraryDatabase reopened = new LibraryDatabase(() -> folder)) {
            assertThat(reopened.path()).isEqualTo(folder.resolve("library.db"));
            assertThat(new SqliteListeningHistory(reopened).recent(10)).containsExactly(SWEDEN);
        }
    }

    @Test
    void listsEachRecentTrackOnceByItsLastListen() throws IOException {
        try (LibraryDatabase library = new LibraryDatabase(() -> folder)) {
            SqliteListeningHistory history = new SqliteListeningHistory(library);
            history.record(SWEDEN);
            history.record(CAT);
            history.record(new Listen(
                    SWEDEN.trackId(), NIGHT.plusSeconds(900), Duration.ofSeconds(3), Listen.Outcome.STOPPED));

            assertThat(history.recentTracks(10))
                    .containsExactly(
                            new RecentTrack(SWEDEN.trackId(), NIGHT.plusSeconds(900)),
                            new RecentTrack(CAT.trackId(), NIGHT.plusSeconds(300)));
            assertThat(history.recentTracks(1)).hasSize(1);
        }
    }

    @Test
    void addsUpEachTracksListeningFromAMomentOn() throws IOException {
        try (LibraryDatabase library = new LibraryDatabase(() -> folder)) {
            SqliteListeningHistory history = new SqliteListeningHistory(library);
            history.record(SWEDEN);
            history.record(CAT);
            history.record(
                    new Listen(CAT.trackId(), NIGHT.plusSeconds(900), Duration.ofSeconds(30), Listen.Outcome.STOPPED));

            assertThat(history.listeningSince(NIGHT))
                    .containsExactly(
                            new TrackListening(SWEDEN.trackId(), Duration.ofMillis(215_123), 1),
                            new TrackListening(CAT.trackId(), Duration.ofSeconds(42), 2));
            assertThat(history.listeningSince(NIGHT.plusSeconds(600)))
                    .containsExactly(new TrackListening(CAT.trackId(), Duration.ofSeconds(30), 1));
        }
    }

    @Test
    void startsEmpty() throws IOException {
        try (LibraryDatabase library = new LibraryDatabase(() -> folder)) {
            assertThat(new SqliteListeningHistory(library).recent(10)).isEmpty();
            assertThat(new SqliteListeningHistory(library).recentTracks(10)).isEmpty();
        }
    }
}
