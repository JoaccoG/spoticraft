package io.github.joaccog.spoticraft.core.collections;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * A list of tracks the listener makes, names and orders by hand. The same track may show up more than once, so a track
 * is known by its place in the list as well as by its ID. Changing a playlist gives a new one.
 *
 * @param id what tells the playlist apart from every other, whatever its name
 * @param name the name the listener gave it, never blank
 * @param created when the listener made it
 * @param tracks the IDs of its tracks, in the order they play
 */
public record Playlist(String id, String name, Instant created, List<String> tracks) {
    /** The longest name a playlist takes. */
    public static final int NAME_LIMIT = 64;

    public Playlist {
        name = name.strip();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("A playlist needs a name");
        }
        if (name.length() > NAME_LIMIT) {
            throw new IllegalArgumentException("A playlist's name takes up to " + NAME_LIMIT + " characters");
        }
        tracks = List.copyOf(tracks);
    }

    /** The same playlist under another name. */
    public Playlist renamed(String newName) {
        return new Playlist(id, newName, created, tracks);
    }

    /** Whether the playlist has the track anywhere. */
    public boolean contains(String trackId) {
        return tracks.contains(trackId);
    }

    /** Whether the track is at that place, from 0. */
    public boolean has(int place, String trackId) {
        return place >= 0 && place < tracks.size() && tracks.get(place).equals(trackId);
    }

    /** The playlist with a track added after the last. */
    public Playlist plus(String trackId) {
        List<String> changed = new ArrayList<>(tracks);
        changed.add(trackId);
        return new Playlist(id, name, created, changed);
    }

    /** The playlist without the track at a place, from 0. */
    public Playlist minus(int place) {
        List<String> changed = new ArrayList<>(tracks);
        changed.remove(place);
        return new Playlist(id, name, created, changed);
    }

    /**
     * The playlist with a track moved to another place, shifting the tracks in between.
     *
     * @param from where the track is, from 0
     * @param to where it goes, as a place in the list once it is out of the way
     */
    public Playlist moved(int from, int to) {
        List<String> changed = new ArrayList<>(tracks);
        changed.add(to, changed.remove(from));
        return new Playlist(id, name, created, changed);
    }
}
