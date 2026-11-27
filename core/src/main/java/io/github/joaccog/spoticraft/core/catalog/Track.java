package io.github.joaccog.spoticraft.core.catalog;

import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * A track in the catalog. The dataset fills in its album, composers, tags and game version when it describes the
 * track. Otherwise its source's tags fill in what they can: the title, the album, the artists as composers and the
 * number. A track neither describes takes its title from its ID. Its places come from the game's sound events.
 *
 * @param id the track's ID (ADR-0011)
 * @param title the name the library shows
 * @param source the ID of the source that provides it
 * @param gameVersion the Java Edition version that added the track, such as {@code 1.18}
 * @param places where the game plays it, in {@link Place#ORDER}
 * @param number its place in its album, counted from 1, when its source's tags tell
 */
public record Track(
        String id,
        String title,
        String source,
        @Nullable Album album,
        List<Composer> composers,
        List<Tag> tags,
        @Nullable String gameVersion,
        List<Place> places,
        @Nullable Integer number) {
    public Track {
        composers = List.copyOf(composers);
        tags = List.copyOf(tags);
        places = List.copyOf(places);
    }

    /** Whether the dataset describes this track. Only the dataset gives a track the game version that added it. */
    public boolean curated() {
        return gameVersion != null;
    }
}
