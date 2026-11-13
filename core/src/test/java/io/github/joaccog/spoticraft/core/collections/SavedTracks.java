package io.github.joaccog.spoticraft.core.collections;

import java.util.ArrayList;
import java.util.List;

/** Keeps a list of track IDs in memory, as a library would on disk. */
final class SavedTracks implements TrackListStore {
    final List<String> saved = new ArrayList<>();

    @Override
    public List<String> load() {
        return List.copyOf(saved);
    }

    @Override
    public void save(List<String> trackIds) {
        saved.clear();
        saved.addAll(trackIds);
    }
}
