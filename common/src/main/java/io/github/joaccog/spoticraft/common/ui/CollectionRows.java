package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.catalog.Composer;
import io.github.joaccog.spoticraft.core.catalog.FallbackTitle;
import io.github.joaccog.spoticraft.core.catalog.Tag;
import io.github.joaccog.spoticraft.core.catalog.TagKind;
import io.github.joaccog.spoticraft.core.catalog.Track;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.stream.Collectors;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * A collection's tracks as rows of fixed height, in the collection's order, with the headings the collection puts
 * between them. A track the library no longer has keeps its place, named from its ID, and shows as unavailable until
 * it comes back.
 *
 * @param rows every row, top to bottom
 * @param headings the headings between the rows, top to bottom
 */
record CollectionRows(List<Row> rows, List<Heading> headings) {
    static final int TRACK_HEIGHT = TrackRows.TRACK_HEIGHT;

    CollectionRows {
        rows = List.copyOf(rows);
        headings = List.copyOf(headings);
    }

    /** The tracks of a collection, with its headings and its faint tracks. */
    static CollectionRows of(TrackCollection collection, LibraryState state) {
        return of(
                collection.tracks(state),
                state,
                place -> collection.headingBefore(state, place),
                (place, trackId) -> collection.faint(state, place, trackId));
    }

    /**
     * @param trackIds the IDs of the collection's tracks, in order
     */
    static CollectionRows of(List<String> trackIds, LibraryState state) {
        return of(trackIds, state, place -> null, (place, trackId) -> false);
    }

    /**
     * @param trackIds the IDs of the tracks, in order
     * @param headingBefore the heading above the track at a place, or null
     * @param faint whether the track at a place shows faint
     */
    static CollectionRows of(
            List<String> trackIds,
            LibraryState state,
            IntFunction<@Nullable Component> headingBefore,
            BiPredicate<Integer, String> faint) {
        Map<String, Track> library = state.albums().stream()
                .map(AlbumGroup::tracks)
                .flatMap(List::stream)
                .collect(Collectors.toMap(Track::id, Function.identity(), (first, second) -> first));
        List<Row> rows = new ArrayList<>();
        List<Heading> headings = new ArrayList<>();
        int available = 0;
        int top = 0;
        for (int place = 0; place < trackIds.size(); place++) {
            Component heading = headingBefore.apply(place);
            if (heading != null) {
                headings.add(new Heading(heading, top));
                top += TRACK_HEIGHT;
            }
            String trackId = trackIds.get(place);
            Track track = library.get(trackId);
            if (track == null) {
                rows.add(new Row(place, top, -1, trackId, FallbackTitle.of(trackId), "", List.of(), false, false));
                top += TRACK_HEIGHT;
                continue;
            }
            rows.add(new Row(
                    place,
                    top,
                    available++,
                    trackId,
                    track.title(),
                    track.composers().stream().map(Composer::name).collect(Collectors.joining(", ")),
                    track.tags().stream()
                            .filter(tag -> tag.kind() == TagKind.MOOD)
                            .map(Tag::id)
                            .toList(),
                    Objects.equals(state.playing(), trackId),
                    faint.test(place, trackId)));
            top += TRACK_HEIGHT;
        }
        return new CollectionRows(rows, headings);
    }

    /** The height of every row and heading together. */
    int height() {
        return (rows.size() + headings.size()) * TRACK_HEIGHT;
    }

    /** The row at a height from the top, if any. */
    @Nullable
    Row at(int offset) {
        return rows.stream()
                .filter(row -> row.top() <= offset && offset < row.top() + TRACK_HEIGHT)
                .findFirst()
                .orElse(null);
    }

    /** The IDs of the tracks the library has, in the collection's order: the list the collection plays. */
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
     * @param to its place in the collection once it moves
     * @param line how far from the top of the list the line between the rows where it lands is
     */
    record Drop(int to, int line) {}

    /**
     * A heading between the rows, such as the name of a playlist.
     *
     * @param top how far from the top of the list it starts
     */
    record Heading(Component label, int top) {}

    /**
     * A track of the collection.
     *
     * @param place where it is in the collection, from 0
     * @param top how far from the top of the list it starts
     * @param playablePlace where it is in {@link #playable()}, or -1 when the library does not have it
     * @param moods the IDs of its mood tags
     * @param playing whether it is the track that plays
     * @param faint whether it shows faint, as a track the collection has but does not play
     */
    record Row(
            int place,
            int top,
            int playablePlace,
            String trackId,
            String title,
            String composers,
            List<String> moods,
            boolean playing,
            boolean faint) {
        Row {
            moods = List.copyOf(moods);
        }

        /** Whether the library has the track, so it can play. */
        boolean available() {
            return playablePlace >= 0;
        }
    }
}
