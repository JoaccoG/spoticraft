package io.github.joaccog.spoticraft.core.catalog;

import io.github.joaccog.spoticraft.api.event.EventBus;
import io.github.joaccog.spoticraft.api.source.SourceChanged;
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
import org.jspecify.annotations.Nullable;

/**
 * Every track Spoticraft knows about, gathered from its sources. Reads are safe from any thread and always see a
 * whole catalog, never one that is half rebuilt.
 */
@Singleton
public final class Catalog {
    private final Set<TrackSource> sources;
    private final EventBus events;
    private volatile SortedMap<String, Track> tracks = Collections.emptySortedMap();
    /** What the last refresh described the tracks with, until the game loads its resources again. */
    private @Nullable Dataset dataset;

    private @Nullable Placements placements;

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
        this.dataset = dataset;
        this.placements = placements;
        SortedMap<String, Track> found = new TreeMap<>();
        for (TrackSource source : sources) {
            for (SourceTrack track : source.tracks()) {
                found.putIfAbsent(track.id(), describe(track, source.id(), dataset, placements));
            }
        }
        tracks = Collections.unmodifiableSortedMap(found);
        long curated = found.values().stream().filter(Track::curated).count();
        long placed = found.values().stream()
                .filter(track -> !track.places().isEmpty())
                .count();
        events.publish(new CatalogUpdated(found.size(), (int) curated, (int) placed));
    }

    /** Asks the sources again whenever one of them says its tracks changed. */
    public void start() {
        events.subscribe(SourceChanged.class, changed -> reload());
    }

    /**
     * Asks every source for its tracks again and describes them as the last refresh did. Before the first refresh it
     * does nothing, since the game has not loaded the dataset yet.
     */
    public synchronized void reload() {
        Dataset lastDataset = dataset;
        Placements lastPlacements = placements;
        if (lastDataset != null && lastPlacements != null) {
            refresh(lastDataset, lastPlacements);
        }
    }

    /** Every track, sorted by ID. */
    public List<Track> tracks() {
        return List.copyOf(tracks.values());
    }

    public Optional<Track> track(String id) {
        return Optional.ofNullable(tracks.get(id));
    }

    private static Track describe(SourceTrack track, String source, Dataset dataset, Placements placements) {
        String id = track.id();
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
                        places,
                        null))
                .orElseGet(() -> new Track(
                        id,
                        track.tags().title() == null
                                ? FallbackTitle.of(id)
                                : track.tags().title(),
                        source,
                        null,
                        List.of(),
                        List.of(),
                        null,
                        places,
                        null));
    }
}
