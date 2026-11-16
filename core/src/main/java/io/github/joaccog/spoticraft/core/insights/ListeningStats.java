package io.github.joaccog.spoticraft.core.insights;

import io.github.joaccog.spoticraft.core.catalog.Album;
import io.github.joaccog.spoticraft.core.catalog.Composer;
import io.github.joaccog.spoticraft.core.catalog.FallbackTitle;
import io.github.joaccog.spoticraft.core.catalog.Track;
import java.time.Duration;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * What the listener listened to over a period: how long in all, how many times a track started, and the tracks,
 * albums and composers they listened to the longest. A track with several composers counts in full for each.
 *
 * @param listened how long tracks played in all, without their pauses
 * @param listens how many times a track started
 * @param topTracks the tracks listened to the longest, the longest first
 * @param topAlbums the albums listened to the longest, the longest first
 * @param topComposers the composers listened to the longest, the longest first
 */
public record ListeningStats(
        StatsPeriod period,
        Duration listened,
        int listens,
        List<Ranked> topTracks,
        List<Ranked> topAlbums,
        List<Ranked> topComposers) {
    /** How many tracks the statistics rank. */
    public static final int TOP_TRACKS = 10;
    /** How many albums and composers the statistics rank. */
    public static final int TOP_GROUPS = 5;

    public ListeningStats {
        topTracks = List.copyOf(topTracks);
        topAlbums = List.copyOf(topAlbums);
        topComposers = List.copyOf(topComposers);
    }

    /** No listening at all. */
    public static ListeningStats empty(StatsPeriod period) {
        return new ListeningStats(period, Duration.ZERO, 0, List.of(), List.of(), List.of());
    }

    /**
     * The statistics of a period from how much each track was listened to.
     *
     * @param catalog finds a track the catalog has, to name it and know its album and composers
     */
    public static ListeningStats of(
            StatsPeriod period, List<TrackListening> listening, Function<String, Optional<Track>> catalog) {
        Duration listened = Duration.ZERO;
        int listens = 0;
        Map<String, Ranked> tracks = new LinkedHashMap<>();
        Map<String, Ranked> albums = new LinkedHashMap<>();
        Map<String, Ranked> composers = new LinkedHashMap<>();
        for (TrackListening track : listening) {
            listened = listened.plus(track.listened());
            listens += track.listens();
            Optional<Track> known = catalog.apply(track.trackId());
            String title = known.map(Track::title).orElseGet(() -> FallbackTitle.of(track.trackId()));
            add(tracks, track.trackId(), title, track.listened());
            Album album = known.map(Track::album).orElse(null);
            if (album != null) {
                add(albums, album.id(), album.title(), track.listened());
            }
            for (Composer composer : known.map(Track::composers).orElse(List.of())) {
                add(composers, composer.id(), composer.name(), track.listened());
            }
        }
        return new ListeningStats(
                period,
                listened,
                listens,
                top(tracks, TOP_TRACKS),
                top(albums, TOP_GROUPS),
                top(composers, TOP_GROUPS));
    }

    private static void add(Map<String, Ranked> ranked, String id, String name, Duration listened) {
        ranked.merge(id, new Ranked(id, name, listened), (kept, more) -> kept.plus(more.listened()));
    }

    private static List<Ranked> top(Map<String, Ranked> ranked, int limit) {
        return ranked.values().stream()
                .sorted(Comparator.comparing(Ranked::listened).reversed().thenComparing(Ranked::name))
                .limit(limit)
                .toList();
    }

    /**
     * A track, album or composer and how long it was listened to.
     *
     * @param id its ID: a track's, an album's or a composer's
     * @param name the name the library shows
     */
    public record Ranked(String id, String name, Duration listened) {
        Ranked plus(Duration more) {
            return new Ranked(id, name, listened.plus(more));
        }
    }
}
