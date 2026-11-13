package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.catalog.Composer;
import io.github.joaccog.spoticraft.core.catalog.Track;
import io.github.joaccog.spoticraft.core.playback.UpNext;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/**
 * Up next as rows: the track playing, then the tracks queued, then the list's tracks still to come, each part under a
 * heading and left out while it is empty. Tracks the library no longer has and tracks the listener never wants to hear
 * are left out too, since they never play, and the others keep their places, so a row still names the place the
 * player knows the track by.
 *
 * @param rows every row, top to bottom
 */
record UpNextRows(List<Row> rows) {
    static final int HEADING_HEIGHT = 16;
    static final int TRACK_HEIGHT = 22;

    UpNextRows {
        rows = List.copyOf(rows);
    }

    static UpNextRows of(LibraryState state) {
        Map<String, Track> library = state.albums().stream()
                .map(AlbumGroup::tracks)
                .flatMap(List::stream)
                .collect(Collectors.toMap(Track::id, Function.identity(), (first, second) -> first));
        List<Row> rows = new ArrayList<>();
        Track playing = state.nowPlaying();
        if (playing != null) {
            rows.add(new HeadingRow(height(rows), Part.NOW_PLAYING));
            rows.add(
                    new TrackRow(height(rows), Part.NOW_PLAYING, 0, playing.id(), playing.title(), composers(playing)));
        }
        UpNext upNext = state.upNext();
        addPart(rows, Part.QUEUED, upNext.queued(), 0, library, state);
        addPart(rows, Part.LISTED, upNext.listed(), 1, library, state);
        return new UpNextRows(rows);
    }

    /** The height of every row together. */
    int height() {
        return rows.isEmpty() ? 0 : rows.getLast().top() + rows.getLast().height();
    }

    /** The row at a height from the top, if any. */
    @Nullable
    Row at(int offset) {
        for (Row row : rows) {
            if (offset >= row.top() && offset < row.top() + row.height()) {
                return row;
            }
        }
        return null;
    }

    /** The queued tracks' rows, in the order they play. */
    List<TrackRow> queued() {
        return rows.stream()
                .filter(row -> row instanceof TrackRow track && track.part() == Part.QUEUED)
                .map(TrackRow.class::cast)
                .toList();
    }

    /**
     * Where a queued track goes when the player drops it at a height from the top: before the first other queued track
     * whose middle is below that height, or after the last.
     *
     * @return the place it goes to and where the line that shows it is, or null when it stays where it is
     */
    @Nullable
    Drop drop(TrackRow held, int offset) {
        List<TrackRow> others =
                queued().stream().filter(track -> track.place() != held.place()).toList();
        if (others.isEmpty()) {
            return null;
        }
        int before = (int) others.stream()
                .filter(track -> track.top() + track.height() / 2 < offset)
                .count();
        int to;
        int line;
        if (before < others.size()) {
            TrackRow next = others.get(before);
            to = next.place() > held.place() ? next.place() - 1 : next.place();
            line = next.top();
        } else {
            TrackRow last = others.getLast();
            to = last.place() > held.place() ? last.place() : last.place() + 1;
            line = last.top() + last.height();
        }
        return to == held.place() ? null : new Drop(to, line);
    }

    /**
     * @param first the place of the part's first track
     */
    private static void addPart(
            List<Row> rows,
            Part part,
            List<String> trackIds,
            int first,
            Map<String, Track> library,
            LibraryState state) {
        List<Row> tracks = new ArrayList<>();
        int top = height(rows) + HEADING_HEIGHT;
        for (int i = 0; i < trackIds.size(); i++) {
            Track track = library.get(trackIds.get(i));
            if (track != null && !state.blocks(track.id())) {
                tracks.add(new TrackRow(top, part, first + i, track.id(), track.title(), composers(track)));
                top += TRACK_HEIGHT;
            }
        }
        if (!tracks.isEmpty()) {
            rows.add(new HeadingRow(height(rows), part));
            rows.addAll(tracks);
        }
    }

    private static int height(List<Row> rows) {
        return rows.isEmpty() ? 0 : rows.getLast().top() + rows.getLast().height();
    }

    private static String composers(Track track) {
        return track.composers().stream().map(Composer::name).collect(Collectors.joining(", "));
    }

    /**
     * Where a dragged queued track lands.
     *
     * @param to its place in the queue once it moves, as {@link LibraryIntent.MoveQueued} takes it
     * @param line how far from the top of the list the line between the rows where it lands is
     */
    record Drop(int to, int line) {}

    /** The parts of Up next, in the order they show. */
    enum Part {
        NOW_PLAYING,
        QUEUED,
        LISTED
    }

    /** One line of Up next. */
    sealed interface Row permits HeadingRow, TrackRow {
        /** How far from the top of the panel's list it starts. */
        int top();

        int height();
    }

    /** The heading over one part. */
    record HeadingRow(int top, Part part) implements Row {
        @Override
        public int height() {
            return HEADING_HEIGHT;
        }
    }

    /**
     * A track.
     *
     * @param place where the player knows it: 0 for the track playing, its place in the queue from 0, or how many
     *     steps ahead in the list it is, from 1
     */
    record TrackRow(int top, Part part, int place, String trackId, String title, String composers) implements Row {
        @Override
        public int height() {
            return TRACK_HEIGHT;
        }
    }
}
