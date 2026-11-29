package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.core.catalog.Album;
import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.catalog.Composer;
import io.github.joaccog.spoticraft.core.catalog.Tag;
import io.github.joaccog.spoticraft.core.catalog.TagKind;
import io.github.joaccog.spoticraft.core.catalog.Track;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/**
 * The library as rows of fixed height: a header per album, then its tracks unless the album is collapsed. Fixed
 * heights let the list find the rows in view by arithmetic, so it draws only those however long the library is.
 *
 * @param rows every row, top to bottom
 */
record TrackRows(List<Row> rows) {
    static final int ALBUM_HEIGHT = 24;
    static final int TRACK_HEIGHT = 14;
    /** The key of the group of tracks without an album. */
    static final String NO_ALBUM = "";

    TrackRows {
        rows = List.copyOf(rows);
    }

    /**
     * @param collapsed the keys of the albums whose tracks are hidden
     */
    static TrackRows of(LibraryState state, Set<String> collapsed) {
        List<Row> rows = new ArrayList<>();
        int top = 0;
        for (AlbumGroup group : state.albums()) {
            Album album = group.album();
            String key = album == null ? NO_ALBUM : album.id();
            boolean open = !collapsed.contains(key);
            rows.add(new AlbumRow(
                    top,
                    key,
                    album == null ? null : album.title(),
                    album == null ? null : album.year(),
                    composers(group.tracks()),
                    group.tracks().size(),
                    open));
            top += ALBUM_HEIGHT;
            if (!open) {
                continue;
            }
            int number = 1;
            for (Track track : group.tracks()) {
                rows.add(new TrackRow(
                        top,
                        track.id(),
                        number++,
                        track.title(),
                        composers(List.of(track)),
                        moods(track),
                        Objects.equals(state.playing(), track.id())));
                top += TRACK_HEIGHT;
            }
        }
        return new TrackRows(rows);
    }

    /** Every track in one list, by title, numbered in that order. */
    static TrackRows flat(LibraryState state) {
        List<Row> rows = new ArrayList<>();
        int top = 0;
        int number = 1;
        for (Track track : byTitle(state)) {
            rows.add(new TrackRow(
                    top,
                    track.id(),
                    number++,
                    track.title(),
                    composers(List.of(track)),
                    moods(track),
                    Objects.equals(state.playing(), track.id())));
            top += TRACK_HEIGHT;
        }
        return new TrackRows(rows);
    }

    /** Every track of a state, by title. */
    static List<Track> byTitle(LibraryState state) {
        return state.albums().stream()
                .flatMap(group -> group.tracks().stream())
                .sorted(Comparator.comparing(Track::title, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(Track::id))
                .toList();
    }

    /** The height of every row together. */
    int height() {
        return rows.isEmpty() ? 0 : rows.getLast().top() + rows.getLast().height();
    }

    /** The rows that show, wholly or partly, between two heights from the top. */
    List<Row> between(int from, int to) {
        int first = firstEndingAfter(from);
        List<Row> visible = new ArrayList<>();
        for (int i = first; i < rows.size() && rows.get(i).top() < to; i++) {
            visible.add(rows.get(i));
        }
        return visible;
    }

    /** The row at a height from the top, if any. */
    @Nullable
    Row at(int offset) {
        List<Row> found = between(offset, offset + 1);
        return found.isEmpty() ? null : found.getFirst();
    }

    private int firstEndingAfter(int offset) {
        int low = 0;
        int high = rows.size();
        while (low < high) {
            int middle = (low + high) >>> 1;
            Row row = rows.get(middle);
            if (row.top() + row.height() <= offset) {
                low = middle + 1;
            } else {
                high = middle;
            }
        }
        return low;
    }

    private static String composers(List<Track> tracks) {
        return tracks.stream()
                .flatMap(track -> track.composers().stream())
                .map(Composer::name)
                .distinct()
                .collect(Collectors.joining(", "));
    }

    private static List<String> moods(Track track) {
        return track.tags().stream()
                .filter(tag -> tag.kind() == TagKind.MOOD)
                .map(Tag::id)
                .toList();
    }

    /** One line of the list. */
    sealed interface Row permits AlbumRow, TrackRow {
        /** How far from the top of the list it starts. */
        int top();

        int height();
    }

    /**
     * An album's header.
     *
     * @param title the album's title, or null for the tracks without an album
     * @param year the album's release year, or null for the tracks without an album
     */
    record AlbumRow(
            int top,
            String key,
            @Nullable String title,
            @Nullable Integer year,
            String composers,
            int trackCount,
            boolean open)
            implements Row {
        @Override
        public int height() {
            return ALBUM_HEIGHT;
        }
    }

    /**
     * A track.
     *
     * @param number its place in the album, from 1
     * @param moods the IDs of its mood tags
     * @param playing whether it is the track that plays
     */
    record TrackRow(
            int top, String trackId, int number, String title, String composers, List<String> moods, boolean playing)
            implements Row {
        TrackRow {
            moods = List.copyOf(moods);
        }

        @Override
        public int height() {
            return TRACK_HEIGHT;
        }
    }
}
