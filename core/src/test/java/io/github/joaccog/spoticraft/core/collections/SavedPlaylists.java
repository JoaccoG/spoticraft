package io.github.joaccog.spoticraft.core.collections;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Keeps playlists in memory, as a library would on disk. */
final class SavedPlaylists implements PlaylistStore {
    final Map<String, Playlist> saved = new LinkedHashMap<>();
    PlaylistOrder order = PlaylistOrder.DEFAULT;

    @Override
    public List<Playlist> load() {
        return new ArrayList<>(saved.values());
    }

    @Override
    public void save(Playlist playlist) {
        saved.put(playlist.id(), playlist);
    }

    @Override
    public void delete(String id) {
        saved.remove(id);
    }

    @Override
    public PlaylistOrder loadOrder() {
        return order;
    }

    @Override
    public void saveOrder(PlaylistOrder order) {
        this.order = order;
    }
}
