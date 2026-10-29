package io.github.joaccog.spoticraft.core.catalog;

import java.util.List;

/**
 * A track as its album's dataset file describes it.
 *
 * @param composers the IDs of the track's own composers, or none when it has the album's
 * @param tags the IDs of the track's tags
 */
public record DatasetTrack(String id, String title, String gameVersion, List<String> composers, List<String> tags) {
    public DatasetTrack {
        composers = List.copyOf(composers);
        tags = List.copyOf(tags);
    }
}
