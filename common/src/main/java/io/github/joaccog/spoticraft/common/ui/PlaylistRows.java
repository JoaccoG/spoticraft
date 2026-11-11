package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.catalog.Composer;
import io.github.joaccog.spoticraft.core.catalog.FallbackTitle;
import io.github.joaccog.spoticraft.core.catalog.Tag;
import io.github.joaccog.spoticraft.core.catalog.TagKind;
import io.github.joaccog.spoticraft.core.catalog.Track;
import io.github.joaccog.spoticraft.core.collections.Playlist;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/**
 * A playlist's tracks as rows of fixed height, in the playlist's order. A track the library no longer has keeps its
 * place, named from its ID, and shows as unavailable until it comes back.
 *
 * @param rows every row, top to bottom
 */
record PlaylistRows(List<Row> rows) {
    static final int TRACK_HEIGHT = TrackRows.TRACK_HEIGHT;

    PlaylistRows {
        rows = List.copyOf(rows);
    }

    static PlaylistRows of(Playlist playlist, LibraryState state) {
        Map<String, Track> library = state.albums().stream()
                .map(AlbumGroup::tracks)
                .flatMap(List::stream)
                .collect(Collectors.toMap(Track::id, Function.identity(), (first, second) -> first));
        List<Row> rows = new ArrayList<>();
        int available = 0;
        for (int place = 0; place < playlist.tracks().size(); place++) {
            String trackId = playlist.tracks().get(place);
            Track track = library.get(trackId);
            if (track == null) {
                rows.add(new Row(place, -1, trackId, FallbackTitle.of(trackId), "", List.of(), false));
                continue;
            }
            rows.add(new Row(
                    place,
                    available++,
                    trackId,
                    track.title(),
                    track.composers().stream().map(Composer::name).collect(Collectors.joining(", ")),
                    track.tags().stream()
                            .filter(tag -> tag.kind() == TagKind.MOOD)
                            .map(Tag::id)
                            .toList(),
                    Objects.equals(state.playing(), trackId)));
        }
        return new PlaylistRows(rows);
    }

    /** The height of every row together. */
    int height() {
        return rows.size() * TRACK_HEIGHT;
    }

    /** The row at a height from the top, if any. */
    @Nullable
    Row at(int offset) {
        int place = Math.floorDiv(offset, TRACK_HEIGHT);
        return offset < 0 || place >= rows.size() ? null : rows.get(place);
    }

    /** The IDs of the tracks the library has, in the playlist's order: the list the playlist plays. */
    List<String> playable() {
        return rows.stream().filter(Row::available).map(Row::trackId).toList();
    }

    /**
     * Where a track goes when the player drops it at a height from the top: before the first other track whose middle
     * is below that height, or after the last.
     *
     * @return the place it goes to and where the line that shows it is, or null when it stays where it is
     */
    @Nullable
    Drop drop(Row held, int offset) {
        List<Row> others =
                rows.stream().filter(row -> row.place() != held.place()).toList();
        if (others.isEmpty()) {
            return null;
        }
        int to = (int) others.stream()
                .filter(row -> row.top() + TRACK_HEIGHT / 2 < offset)
                .count();
        if (to == held.place()) {
            return null;
        }
        int line = to < others.size() ? others.get(to).top() : others.getLast().top() + TRACK_HEIGHT;
        return new Drop(to, line);
    }

    /**
     * Where a dragged track lands.
     *
     * @param to its place in the playlist once it moves, as {@link LibraryIntent.MovePlaylistTrack} takes it
     * @param line how far from the top of the list the line between the rows where it lands is
     */
    record Drop(int to, int line) {}

    /**
     * A track of the playlist.
     *
     * @param place where it is in the playlist, from 0
     * @param playablePlace where it is in {@link #playable()}, or -1 when the library does not have it
     * @param moods the IDs of its mood tags
     * @param playing whether it is the track that plays
     */
    record Row(
            int place,
            int playablePlace,
            String trackId,
            String title,
            String composers,
            List<String> moods,
            boolean playing) {
        Row {
            moods = List.copyOf(moods);
        }

        /** Whether the library has the track, so it can play. */
        boolean available() {
            return playablePlace >= 0;
        }

        /** How far from the top of the list it starts. */
        int top() {
            return place * TRACK_HEIGHT;
        }
    }
}
