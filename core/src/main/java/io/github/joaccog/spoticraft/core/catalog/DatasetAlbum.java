package io.github.joaccog.spoticraft.core.catalog;

import java.util.List;

/**
 * An album as its dataset file describes it, with composers and tags still referenced by ID.
 *
 * @param composers the IDs of the album's composers, which its tracks inherit
 */
public record DatasetAlbum(String id, String title, int year, List<String> composers, List<DatasetTrack> tracks) {
    public DatasetAlbum {
        composers = List.copyOf(composers);
        tracks = List.copyOf(tracks);
    }
}
