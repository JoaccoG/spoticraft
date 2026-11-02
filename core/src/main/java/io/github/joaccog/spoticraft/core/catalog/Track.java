package io.github.joaccog.spoticraft.core.catalog;

import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * A track in the catalog. The dataset fills in its album, composers, tags and game version when it describes the
 * track. Otherwise they stay empty and the title comes from the track's ID. Its places come from the game's sound
 * events.
 *
 * @param id the track's ID (ADR-0011)
 * @param title the name the library shows
 * @param source the ID of the source that provides it
 * @param gameVersion the Java Edition version that added the track, such as {@code 1.18}
 * @param places where the game plays it, in {@link Place#ORDER}
 */
public record Track(
        String id,
        String title,
        String source,
        @Nullable Album album,
        List<Composer> composers,
        List<Tag> tags,
        @Nullable String gameVersion,
        List<Place> places) {
    public Track {
        composers = List.copyOf(composers);
        tags = List.copyOf(tags);
        places = List.copyOf(places);
    }

    /** Whether the dataset describes this track. */
    public boolean curated() {
        return album != null;
    }
}
