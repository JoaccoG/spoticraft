package io.github.joaccog.spoticraft.core.catalog;

import io.github.joaccog.spoticraft.api.event.EventBus;
import io.github.joaccog.spoticraft.api.source.SourceChanged;
import io.github.joaccog.spoticraft.api.source.SourceTrack;
import io.github.joaccog.spoticraft.api.source.TrackSource;
import io.github.joaccog.spoticraft.api.source.TrackTags;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
    /** What the ID of an album named by tags starts with, so it never meets an ID of the dataset. */
    static final String TAGGED_ALBUM = "tags:";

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
        shareTaggedAlbums(found);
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
                .orElseGet(() -> tagged(track, source, places));
    }

    /**
     * Gives the tracks whose tags name the same album one album between them. Its year is the earliest their tags
     * tell, since a track whose tags lack the year still belongs to the album.
     */
    private static void shareTaggedAlbums(Map<String, Track> found) {
        Map<String, Album> shared = new HashMap<>();
        for (Track track : found.values()) {
            Album album = track.album();
            if (album != null && album.id().startsWith(TAGGED_ALBUM)) {
                shared.merge(album.id(), album, Catalog::earlier);
            }
        }
        found.replaceAll((id, track) -> {
            Album album = track.album();
            Album common = album == null ? null : shared.get(album.id());
            return common == null || common.equals(album)
                    ? track
                    : new Track(
                            track.id(),
                            track.title(),
                            track.source(),
                            common,
                            track.composers(),
                            track.tags(),
                            track.gameVersion(),
                            track.places(),
                            track.number());
        });
    }

    /** The album with the earliest year of two that share an ID, keeping the first title. */
    private static Album earlier(Album first, Album second) {
        Integer firstYear = first.year();
        Integer secondYear = second.year();
        if (firstYear == null || (secondYear != null && secondYear < firstYear)) {
            return new Album(first.id(), first.title(), secondYear);
        }
        return first;
    }

    /**
     * Describes a track the dataset does not know with its source's tags. Its artists become its composers, with the
     * IDs the dataset would give them, so a composer the dataset knows is the same composer. Tracks whose tags name
     * the same album share it.
     */
    private static Track tagged(SourceTrack track, String source, List<Place> places) {
        TrackTags tags = track.tags();
        String title = tags.title();
        String albumTitle = tags.album();
        Album album =
                albumTitle == null ? null : new Album(TAGGED_ALBUM + Slug.of(albumTitle), albumTitle, tags.year());
        List<Composer> composers = tags.artists().stream()
                .map(artist -> new Composer(Slug.of(artist), artist))
                .toList();
        return new Track(
                track.id(),
                title == null ? FallbackTitle.of(track.id()) : title,
                source,
                album,
                composers,
                List.of(),
                null,
                places,
                tags.number());
    }
}
