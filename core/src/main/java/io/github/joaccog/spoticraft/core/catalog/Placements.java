package io.github.joaccog.spoticraft.core.catalog;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Where the game plays each track, worked out from its sound events. An event plays the files it lists and every file
 * of the events it lists in turn, so a track in {@code music.game} also plays in {@code music.creative}, which lists
 * that event.
 */
public final class Placements {
    private static final Placements NONE = new Placements(Map.of());

    private final Map<String, List<Place>> byTrack;

    private Placements(Map<String, List<Place>> byTrack) {
        this.byTrack = Map.copyOf(byTrack);
    }

    /** Placements that know no sound events, so every track plays nowhere. */
    public static Placements none() {
        return NONE;
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Every place the game plays a track, in {@link Place#ORDER}. Empty when no sound event uses it. */
    public List<Place> of(String trackId) {
        return byTrack.getOrDefault(trackId, List.of());
    }

    /** Gathers the sound events of every resource pack, from the lowest to the highest. */
    public static final class Builder {
        private final Map<String, List<SoundEntry>> events = new LinkedHashMap<>();

        private Builder() {}

        /**
         * Adds what one pack says a sound event plays. A pack adds to what the packs below it gave the event, unless
         * it asks to replace it.
         *
         * @param id the event's ID, such as {@code minecraft:music.game}
         * @param replace whether to drop what the packs below gave the event
         */
        public Builder event(String id, boolean replace, List<SoundEntry> entries) {
            List<SoundEntry> known = events.computeIfAbsent(id, key -> new ArrayList<>());
            if (replace) {
                known.clear();
            }
            known.addAll(entries);
            return this;
        }

        public Placements build() {
            Map<String, Set<Place>> places = new HashMap<>();
            for (String event : events.keySet()) {
                Place place = Place.of(event);
                for (String track : files(event, new HashSet<>())) {
                    places.computeIfAbsent(track, key -> new TreeSet<>(Place.ORDER))
                            .add(place);
                }
            }
            Map<String, List<Place>> byTrack = new HashMap<>();
            places.forEach((track, set) -> byTrack.put(track, List.copyOf(set)));
            return new Placements(byTrack);
        }

        /** The files an event plays, following the events it lists. An event that lists itself stops there. */
        private Set<String> files(String event, Set<String> visited) {
            Set<String> files = new HashSet<>();
            if (!visited.add(event)) {
                return files;
            }
            for (SoundEntry entry : events.getOrDefault(event, List.of())) {
                switch (entry) {
                    case SoundEntry.File file -> files.add(file.track());
                    case SoundEntry.Event nested -> files.addAll(files(nested.id(), visited));
                }
            }
            return files;
        }
    }

    /** One entry of a sound event: a sound file, or another event whose files it plays too. */
    public sealed interface SoundEntry {
        /**
         * A sound file.
         *
         * @param track the file's ID, in the form tracks use (ADR-0011)
         */
        record File(String track) implements SoundEntry {}

        /**
         * Another sound event.
         *
         * @param id the event's ID
         */
        record Event(String id) implements SoundEntry {}
    }
}
