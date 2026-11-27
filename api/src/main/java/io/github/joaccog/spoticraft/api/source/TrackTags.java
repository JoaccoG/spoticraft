package io.github.joaccog.spoticraft.api.source;

import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * What a source knows about a track on its own, such as the tags inside an imported file. The library shows it when
 * the curated dataset does not describe the track. Every part may be missing.
 *
 * @param title the track's name
 * @param artists who made the track, in the order the source lists them
 * @param album the name of the album the track belongs to
 * @param year the year the track or its album came out
 * @param number the track's place in its album, counted from 1
 */
public record TrackTags(
        @Nullable String title,
        List<String> artists,
        @Nullable String album,
        @Nullable Integer year,
        @Nullable Integer number) {
    /** A track its source knows nothing about. */
    public static final TrackTags NONE = new TrackTags(null, List.of(), null, null, null);

    public TrackTags {
        artists = List.copyOf(artists);
    }

    /** A track its source only knows the name of. */
    public static TrackTags titled(String title) {
        return new TrackTags(title, List.of(), null, null, null);
    }
}
