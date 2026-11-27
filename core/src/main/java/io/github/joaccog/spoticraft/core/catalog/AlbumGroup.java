package io.github.joaccog.spoticraft.core.catalog;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * The tracks of one album, as the library lists them.
 *
 * @param album the album, or null for the tracks the dataset places in no album
 * @param tracks the album's tracks: the numbered ones by number, then the rest by title
 */
public record AlbumGroup(@Nullable Album album, List<Track> tracks) {
    private static final Comparator<Album> RELEASE_ORDER = Comparator.comparing(
                    Album::year, Comparator.nullsLast(Comparator.<Integer>naturalOrder()))
            .thenComparing(Album::title, String.CASE_INSENSITIVE_ORDER);
    private static final Comparator<Track> IN_ALBUM_ORDER = Comparator.comparing(
                    Track::number, Comparator.nullsLast(Comparator.<Integer>naturalOrder()))
            .thenComparing(Track::title, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(Track::id);

    public AlbumGroup {
        tracks = List.copyOf(tracks);
    }

    /**
     * Groups tracks by album: albums in release order, by year and then title, then the albums of unknown year, and
     * last the tracks without an album.
     */
    public static List<AlbumGroup> of(Collection<Track> tracks) {
        Map<Album, List<Track>> byAlbum = new LinkedHashMap<>();
        List<Track> withoutAlbum = new ArrayList<>();
        for (Track track : tracks) {
            Album album = track.album();
            if (album == null) {
                withoutAlbum.add(track);
            } else {
                byAlbum.computeIfAbsent(album, key -> new ArrayList<>()).add(track);
            }
        }
        List<AlbumGroup> groups = new ArrayList<>();
        byAlbum.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(RELEASE_ORDER))
                .forEach(entry -> groups.add(new AlbumGroup(entry.getKey(), sorted(entry.getValue()))));
        if (!withoutAlbum.isEmpty()) {
            groups.add(new AlbumGroup(null, sorted(withoutAlbum)));
        }
        return List.copyOf(groups);
    }

    private static List<Track> sorted(List<Track> tracks) {
        return tracks.stream().sorted(IN_ALBUM_ORDER).toList();
    }
}
