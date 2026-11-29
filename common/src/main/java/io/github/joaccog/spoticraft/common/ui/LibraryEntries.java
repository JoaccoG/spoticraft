package io.github.joaccog.spoticraft.common.ui;

import com.google.common.base.Splitter;
import io.github.joaccog.spoticraft.core.catalog.Album;
import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.catalog.Composer;
import io.github.joaccog.spoticraft.core.catalog.Track;
import io.github.joaccog.spoticraft.core.collections.Playlist;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.minecraft.network.chat.Component;

/**
 * What the Albums, Composers and Playlists chips list: one row per album, composer or playlist, which opens its page.
 * A search keeps the rows whose name, or for an album its composers, holds every word typed.
 */
final class LibraryEntries {
    private static final Splitter WORDS = Splitter.on(Pattern.compile("\\s+")).omitEmptyStrings();

    private LibraryEntries() {}

    /** Every album, in release order. */
    static List<Entry> albums(LibraryState state, String query) {
        List<Entry> entries = new ArrayList<>();
        for (AlbumGroup group : state.albums()) {
            Album album = group.album();
            if (album == null) {
                continue;
            }
            String composers = composers(group.tracks());
            if (!matches(query, album.title(), composers)) {
                continue;
            }
            String detail = (album.year() == null ? "" : album.year() + " · ")
                    + (composers.isEmpty() ? "" : composers + " · ")
                    + tracks(group.tracks().size()).getString();
            entries.add(new Entry(album.title(), detail, group.tracks(), new TrackCollection.OfAlbum(album.id())));
        }
        return entries;
    }

    /** Every composer, by name. */
    static List<Entry> composers(LibraryState state, String query) {
        Map<String, Composer> composers = new LinkedHashMap<>();
        Map<String, List<Track>> tracks = new LinkedHashMap<>();
        for (AlbumGroup group : state.albums()) {
            for (Track track : group.tracks()) {
                for (Composer composer : track.composers()) {
                    composers.putIfAbsent(composer.id(), composer);
                    tracks.computeIfAbsent(composer.id(), id -> new ArrayList<>())
                            .add(track);
                }
            }
        }
        return composers.values().stream()
                .filter(composer -> matches(query, composer.name()))
                .sorted(Comparator.comparing(Composer::name, String.CASE_INSENSITIVE_ORDER))
                .map(composer -> {
                    List<Track> theirs = tracks.getOrDefault(composer.id(), List.of());
                    long albums = theirs.stream()
                            .map(Track::album)
                            .filter(Objects::nonNull)
                            .distinct()
                            .count();
                    String detail = tracks(theirs.size()).getString()
                            + (albums == 0 ? "" : " · " + albums(albums).getString());
                    return new Entry(composer.name(), detail, List.of(), new TrackCollection.OfComposer(composer.id()));
                })
                .toList();
    }

    /** Every playlist, in the order the sidebar lists them. */
    static List<Entry> playlists(LibraryState state, String query) {
        return state.playlists().stream()
                .filter(playlist -> matches(query, playlist.name()))
                .map(LibraryEntries::playlist)
                .toList();
    }

    private static Entry playlist(Playlist playlist) {
        return new Entry(
                playlist.name(),
                tracks(playlist.tracks().size()).getString(),
                List.of(),
                new TrackCollection.OfPlaylist(playlist.id()));
    }

    /** Whether every word of a search shows up in one of the texts. A blank search keeps everything. */
    private static boolean matches(String query, String... texts) {
        String haystack = String.join(" ", texts).toLowerCase(Locale.ROOT);
        for (String word : WORDS.split(query.toLowerCase(Locale.ROOT))) {
            if (!haystack.contains(word)) {
                return false;
            }
        }
        return true;
    }

    private static String composers(List<Track> tracks) {
        return tracks.stream()
                .flatMap(track -> track.composers().stream())
                .map(Composer::name)
                .distinct()
                .collect(Collectors.joining(", "));
    }

    private static Component albums(long count) {
        return Component.translatable(
                count == 1 ? "spoticraft.player.album.count" : "spoticraft.player.albums.count", count);
    }

    private static Component tracks(int count) {
        return Component.translatable(count == 1 ? "spoticraft.player.track" : "spoticraft.player.tracks", count);
    }

    /**
     * One row of the list.
     *
     * @param tracks the tracks whose covers the row may show, or none for a row that shows no cover
     * @param target the page the row opens
     */
    record Entry(String title, String detail, List<Track> tracks, TrackCollection target) {
        Entry {
            tracks = List.copyOf(tracks);
        }
    }
}
