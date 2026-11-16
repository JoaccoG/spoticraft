package io.github.joaccog.spoticraft.core.catalog;

import io.github.joaccog.spoticraft.api.event.EventBus;
import io.github.joaccog.spoticraft.api.source.SourceTrack;
import io.github.joaccog.spoticraft.api.source.TrackSource;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Every track Spoticraft knows about, gathered from its sources. Reads are safe from any thread and always see a
 * whole catalog, never one that is half rebuilt.
 */
@Singleton
public final class Catalog {
    private final Set<TrackSource> sources;
    private final EventBus events;
    private volatile SortedMap<String, Track> tracks = Collections.emptySortedMap();

    @Inject
    public Catalog(Set<TrackSource> sources, EventBus events) {
        this.sources = sources;
        this.events = events;
    }

    /**
     * Asks every source for its tracks, gives each one what the dataset knows about it and where the game plays it,
     * replaces the catalog with them and publishes {@link CatalogUpdated}. A track ID belongs to one source: when two sources provide the same ID, the
     * catalog keeps the first source's track.
     */
    public synchronized void refresh(Dataset dataset, Placements placements) {
        SortedMap<String, Track> found = new TreeMap<>();
        for (TrackSource source : sources) {
            for (SourceTrack track : source.tracks()) {
                found.putIfAbsent(track.id(), describe(track.id(), source.id(), dataset, placements));
            }
        }
        tracks = Collections.unmodifiableSortedMap(found);
        long curated = found.values().stream().filter(Track::curated).count();
        long placed = found.values().stream()
                .filter(track -> !track.places().isEmpty())
                .count();
        events.publish(new CatalogUpdated(found.size(), (int) curated, (int) placed));
    }

    /** Every track, sorted by ID. */
    public List<Track> tracks() {
        return List.copyOf(tracks.values());
    }

    public Optional<Track> track(String id) {
        return Optional.ofNullable(tracks.get(id));
    }

    /** The tracks the game plays somewhere, sorted by ID: in a situation, a biome, from a music disc. */
    public List<Track> playedAt(Place place) {
        return tracks.values().stream()
                .filter(track -> track.places().contains(place))
                .toList();
    }

    private static Track describe(String id, String source, Dataset dataset, Placements placements) {
        List<Place> places = placements.of(id);
        return dataset.track(id)
                .map(curated -> new Track(
                        id,
                        curated.title(),
                        source,
                        curated.album(),
                        curated.composers(),
                        curated.tags(),
                        curated.gameVersion(),
                        places))
                .orElseGet(() -> new Track(id, FallbackTitle.of(id), source, null, List.of(), List.of(), null, places));
    }
}
