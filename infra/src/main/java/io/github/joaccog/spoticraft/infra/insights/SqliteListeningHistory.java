package io.github.joaccog.spoticraft.infra.insights;

import io.github.joaccog.spoticraft.core.insights.Listen;
import io.github.joaccog.spoticraft.core.insights.ListeningHistory;
import io.github.joaccog.spoticraft.core.insights.RecentTrack;
import io.github.joaccog.spoticraft.core.insights.TrackListening;
import io.github.joaccog.spoticraft.infra.storage.LibraryDatabase;
import jakarta.inject.Inject;
import java.io.IOException;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Keeps the listening history in the {@code listens} table of the library. Times are milliseconds since 1970 UTC. */
public final class SqliteListeningHistory implements ListeningHistory {
    private final LibraryDatabase library;

    @Inject
    public SqliteListeningHistory(LibraryDatabase library) {
        this.library = library;
    }

    @Override
    public void clear() throws IOException {
        library.get().transaction(connection -> {
            try (PreparedStatement delete = connection.prepareStatement("DELETE FROM listens")) {
                delete.executeUpdate();
            }
            return null;
        });
    }

    @Override
    public void record(Listen listen) throws IOException {
        library.get().transaction(connection -> {
            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT INTO listens (track_id, started_at, played_ms, outcome) VALUES (?, ?, ?, ?)")) {
                insert.setString(1, listen.trackId());
                insert.setLong(2, listen.startedAt().toEpochMilli());
                insert.setLong(3, listen.playedFor().toMillis());
                insert.setString(4, listen.outcome().name().toLowerCase(Locale.ROOT));
                insert.executeUpdate();
            }
            return null;
        });
    }

    @Override
    public List<Listen> recent(int limit) throws IOException {
        return library.get().transaction(connection -> {
            List<Listen> listens = new ArrayList<>();
            try (PreparedStatement select =
                    connection.prepareStatement("SELECT track_id, started_at, played_ms, outcome FROM listens"
                            + " ORDER BY started_at DESC, id DESC LIMIT ?")) {
                select.setInt(1, limit);
                try (ResultSet rows = select.executeQuery()) {
                    while (rows.next()) {
                        listens.add(new Listen(
                                rows.getString(1),
                                Instant.ofEpochMilli(rows.getLong(2)),
                                Duration.ofMillis(rows.getLong(3)),
                                Listen.Outcome.valueOf(rows.getString(4).toUpperCase(Locale.ROOT))));
                    }
                }
            }
            return listens;
        });
    }

    @Override
    public List<RecentTrack> recentTracks(int limit) throws IOException {
        return library.get().transaction(connection -> {
            List<RecentTrack> tracks = new ArrayList<>();
            try (PreparedStatement select =
                    connection.prepareStatement("SELECT track_id, MAX(started_at) AS last_played"
                            + " FROM listens GROUP BY track_id ORDER BY last_played DESC, track_id LIMIT ?")) {
                select.setInt(1, limit);
                try (ResultSet rows = select.executeQuery()) {
                    while (rows.next()) {
                        tracks.add(new RecentTrack(rows.getString(1), Instant.ofEpochMilli(rows.getLong(2))));
                    }
                }
            }
            return tracks;
        });
    }

    @Override
    public List<TrackListening> listeningSince(Instant since) throws IOException {
        return library.get().transaction(connection -> {
            List<TrackListening> tracks = new ArrayList<>();
            try (PreparedStatement select =
                    connection.prepareStatement("SELECT track_id, SUM(played_ms) AS listened, COUNT(*) FROM listens"
                            + " WHERE started_at >= ? GROUP BY track_id ORDER BY listened DESC, track_id")) {
                select.setLong(1, since.toEpochMilli());
                try (ResultSet rows = select.executeQuery()) {
                    while (rows.next()) {
                        tracks.add(new TrackListening(
                                rows.getString(1), Duration.ofMillis(rows.getLong(2)), rows.getInt(3)));
                    }
                }
            }
            return tracks;
        });
    }
}
