package io.github.joaccog.spoticraft.core.catalog;

import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * A track in the catalog. The dataset fills in its album, composers, tags and game version when it describes the
 * track. Otherwise they stay empty and the title comes from the track's ID.
 *
 * @param id the track's ID (ADR-0011)
 * @param title the name the library shows
 * @param source the ID of the source that provides it
 * @param gameVersion the Java Edition version that added the track, such as {@code 1.18}
 */
public record Track(
        String id,
        String title,
        String source,
        @Nullable Album album,
        List<Composer> composers,
        List<Tag> tags,
        @Nullable String gameVersion) {
    public Track {
        composers = List.copyOf(composers);
        tags = List.copyOf(tags);
    }

    /** Whether the dataset describes this track. */
    public boolean curated() {
        return album != null;
    }
}
