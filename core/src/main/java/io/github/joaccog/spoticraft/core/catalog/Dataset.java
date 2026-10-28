package io.github.joaccog.spoticraft.core.catalog;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;

/** The curated metadata of every track the dataset describes, with every reference resolved. */
public final class Dataset {
    private static final Dataset EMPTY = new Dataset(Map.of());

    private final Map<String, TrackMetadata> tracks;

    private Dataset(Map<String, TrackMetadata> tracks) {
        this.tracks = Map.copyOf(tracks);
    }

    public static Dataset empty() {
        return EMPTY;
    }

    public static Builder builder() {
        return new Builder();
    }

    public Optional<TrackMetadata> track(String id) {
        return Optional.ofNullable(tracks.get(id));
    }

    /** How many tracks the dataset describes. */
    public int size() {
        return tracks.size();
    }

    /**
     * Gathers dataset files and resolves their references. Files from several resource packs combine: add them from
     * the lowest priority to the highest, so a later composer, tag or album replaces an earlier one with the same ID.
     */
    public static final class Builder {
        private final Map<String, Composer> composers = new HashMap<>();
        private final Map<String, Tag> tags = new HashMap<>();
        private final SortedMap<String, DatasetAlbum> albums = new TreeMap<>();
        private final List<String> problems = new ArrayList<>();

        private Builder() {}

        public Builder composers(List<Composer> added) {
            added.forEach(composer -> composers.put(composer.id(), composer));
            return this;
        }

        public Builder tags(List<Tag> added) {
            added.forEach(tag -> tags.put(tag.id(), tag));
            return this;
        }

        public Builder album(DatasetAlbum album) {
            albums.put(album.id(), album);
            return this;
        }

        /**
         * Resolves every album and track. A reference to an unknown composer or tag is left out, and a track that two
         * albums list stays in the album whose ID sorts first. Each of these becomes one of the {@link #problems()}.
         */
        public Dataset build() {
            Map<String, TrackMetadata> resolved = new HashMap<>();
            for (DatasetAlbum entry : albums.values()) {
                Album album = new Album(entry.id(), entry.title(), entry.year());
                List<Composer> albumComposers = resolve(entry.composers(), composers, "composer", entry.id());
                for (DatasetTrack track : entry.tracks()) {
                    TrackMetadata existing = resolved.get(track.id());
                    if (existing != null) {
                        problems.add("Album %s lists track %s, which album %s already has"
                                .formatted(
                                        entry.id(), track.id(), existing.album().id()));
                        continue;
                    }
                    List<Composer> trackComposers = track.composers().isEmpty()
                            ? albumComposers
                            : resolve(track.composers(), composers, "composer", track.id());
                    List<Tag> trackTags = resolve(track.tags(), tags, "tag", track.id());
                    resolved.put(
                            track.id(),
                            new TrackMetadata(track.title(), album, trackComposers, trackTags, track.gameVersion()));
                }
            }
            return new Dataset(resolved);
        }

        /** What {@link #build()} had to leave out, in words a resource pack author can act on. */
        public List<String> problems() {
            return List.copyOf(problems);
        }

        private <T> List<T> resolve(List<String> ids, Map<String, T> known, String kind, String owner) {
            List<T> found = new ArrayList<>();
            for (String id : ids) {
                T value = known.get(id);
                if (value == null) {
                    problems.add("%s refers to the unknown %s %s".formatted(owner, kind, id));
                } else {
                    found.add(value);
                }
            }
            return found;
        }
    }
}
