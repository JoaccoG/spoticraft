package io.github.joaccog.spoticraft.core.catalog;

import java.util.List;

/**
 * What the dataset knows about one track, with every reference resolved.
 *
 * @param gameVersion the Java Edition version that added the track, such as {@code 1.18}
 */
public record TrackMetadata(String title, Album album, List<Composer> composers, List<Tag> tags, String gameVersion) {
    public TrackMetadata {
        composers = List.copyOf(composers);
        tags = List.copyOf(tags);
    }
}
