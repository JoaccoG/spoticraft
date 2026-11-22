package io.github.joaccog.spoticraft.core.context;

import io.github.joaccog.spoticraft.api.event.EventBus;
import io.github.joaccog.spoticraft.core.catalog.Catalog;
import io.github.joaccog.spoticraft.core.catalog.Place;
import io.github.joaccog.spoticraft.core.catalog.Track;
import io.github.joaccog.spoticraft.core.collections.Playlist;
import io.github.joaccog.spoticraft.core.collections.Playlists;
import io.github.joaccog.spoticraft.core.playback.PlaceTracks;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/**
 * What the listener changed in the music vanilla Minecraft plays in each place: a playlist a place plays along with
 * its own tracks or in their place, and the tracks a place leaves out. Every change is saved at once and announced
 * with {@link AdjustmentsChanged}. Safe to use from any thread.
 */
@Singleton
public final class GameMusicAdjustments implements PlaceTracks {
    private final GameMusicStore store;
    private final Catalog catalog;
    private final Playlists playlists;
    private final EventBus events;
    private final Map<Place, PlaceAdjustment> adjustments = new HashMap<>();

    @Inject
    public GameMusicAdjustments(GameMusicStore store, Catalog catalog, Playlists playlists, EventBus events) {
        this.store = store;
        this.catalog = catalog;
        this.playlists = playlists;
        this.events = events;
    }

    /** Takes back the saved changes and announces them. Call it once. */
    public void start() {
        Map<Place, PlaceAdjustment> saved = store.load();
        synchronized (this) {
            saved.forEach((place, adjustment) -> {
                if (adjustment.adjusts()) {
                    adjustments.put(place, adjustment);
                }
            });
            announce();
        }
    }

    /** Every place the listener changed. */
    public synchronized Map<Place, PlaceAdjustment> adjustments() {
        return Map.copyOf(adjustments);
    }

    /** What the listener changed in a place, or {@link PlaceAdjustment#NONE}. */
    public synchronized PlaceAdjustment adjustment(Place place) {
        return adjustments.getOrDefault(place, PlaceAdjustment.NONE);
    }

    /** Has a place play a playlist, in place of the one it played. */
    public synchronized void usePlaylist(Place place, String playlistId, PlaylistUse use) {
        change(place, adjustment(place).withPlaylist(playlistId, use));
    }

    /**
     * Stops a place playing its playlist.
     *
     * @return false when it had none
     */
    public synchronized boolean removePlaylist(Place place) {
        PlaceAdjustment adjustment = adjustment(place);
        if (adjustment.playlistId() == null) {
            return false;
        }
        change(place, adjustment.withoutPlaylist());
        return true;
    }

    /**
     * Stops a place playing one of its own tracks.
     *
     * @return false when it left the track out already
     */
    public synchronized boolean leaveOut(Place place, String trackId) {
        PlaceAdjustment adjustment = adjustment(place);
        if (adjustment.leavesOut(trackId)) {
            return false;
        }
        change(place, adjustment.leavingOut(trackId));
        return true;
    }

    /**
     * Has a place play one of its own tracks it left out.
     *
     * @return false when it did not leave the track out
     */
    public synchronized boolean bringBack(Place place, String trackId) {
        PlaceAdjustment adjustment = adjustment(place);
        if (!adjustment.leavesOut(trackId)) {
            return false;
        }
        change(place, adjustment.bringingBack(trackId));
        return true;
    }

    /**
     * Takes a place back to vanilla: its playlist and the tracks it left out are forgotten.
     *
     * @return false when it played as in vanilla already
     */
    public synchronized boolean reset(Place place) {
        if (!adjustments.containsKey(place)) {
            return false;
        }
        change(place, PlaceAdjustment.NONE);
        return true;
    }

    /** The IDs of the tracks a place plays, as the listener changed it, each once. */
    @Override
    public List<String> tracks(Place place) {
        PlaceAdjustment adjustment = adjustment(place);
        List<String> own = catalog.playedAt(place).stream().map(Track::id).toList();
        return adjustment.tracks(own, playlistTracks(adjustment.playlistId()));
    }

    /** The tracks of a playlist that the library has, or null when there is no such playlist. */
    private @Nullable List<String> playlistTracks(@Nullable String playlistId) {
        if (playlistId == null) {
            return null;
        }
        return playlists
                .playlist(playlistId)
                .map(Playlist::tracks)
                .map(tracks -> tracks.stream()
                        .filter(id -> catalog.track(id).isPresent())
                        .toList())
                .orElse(null);
    }

    private void change(Place place, PlaceAdjustment adjustment) {
        if (adjustment.adjusts()) {
            adjustments.put(place, adjustment);
        } else {
            adjustments.remove(place);
        }
        store.save(Map.copyOf(adjustments));
        announce();
    }

    private void announce() {
        events.publish(new AdjustmentsChanged(adjustments));
    }
}
