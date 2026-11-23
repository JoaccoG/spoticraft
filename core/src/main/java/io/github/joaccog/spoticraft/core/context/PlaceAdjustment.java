package io.github.joaccog.spoticraft.core.context;

import java.util.List;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

/**
 * What the listener changed in the music vanilla Minecraft plays in one place: a playlist the place plays and the
 * place's own tracks it leaves out. A place without changes plays as in vanilla.
 *
 * @param playlistId the playlist the place plays, or null
 * @param use how the place plays the playlist
 * @param leftOut the IDs of the place's own tracks it no longer plays
 */
public record PlaceAdjustment(@Nullable String playlistId, PlaylistUse use, List<String> leftOut) {
    /** The place plays as in vanilla. */
    public static final PlaceAdjustment NONE = new PlaceAdjustment(null, PlaylistUse.ADD, List.of());

    public PlaceAdjustment {
        leftOut = leftOut.stream().distinct().toList();
    }

    /** Whether the place plays anything other than in vanilla. */
    public boolean adjusts() {
        return playlistId != null || !leftOut.isEmpty();
    }

    public boolean leavesOut(String trackId) {
        return leftOut.contains(trackId);
    }

    public PlaceAdjustment withPlaylist(String id, PlaylistUse howUsed) {
        return new PlaceAdjustment(id, howUsed, leftOut);
    }

    public PlaceAdjustment withoutPlaylist() {
        return new PlaceAdjustment(null, PlaylistUse.ADD, leftOut);
    }

    public PlaceAdjustment leavingOut(String trackId) {
        return new PlaceAdjustment(
                playlistId,
                use,
                Stream.concat(leftOut.stream(), Stream.of(trackId)).toList());
    }

    public PlaceAdjustment bringingBack(String trackId) {
        return new PlaceAdjustment(
                playlistId,
                use,
                leftOut.stream().filter(id -> !id.equals(trackId)).toList());
    }

    /**
     * Whether the place plays only its playlist. A playlist that is gone or empty leaves the place its own tracks.
     *
     * @param playlist the IDs of the playlist's tracks, or null when it is gone
     */
    public boolean playsOnly(@Nullable List<String> playlist) {
        return playlistId != null && use == PlaylistUse.ONLY && playlist != null && !playlist.isEmpty();
    }

    /**
     * The tracks the place plays, each once.
     *
     * @param own the IDs of the tracks vanilla plays there
     * @param playlist the IDs of its playlist's tracks, or null when it has none or the playlist is gone
     */
    public List<String> tracks(List<String> own, @Nullable List<String> playlist) {
        if (playlist != null && playsOnly(playlist)) {
            return playlist.stream().distinct().toList();
        }
        Stream<String> kept = own.stream().filter(id -> !leftOut.contains(id));
        Stream<String> added = playlistId == null || playlist == null ? Stream.empty() : playlist.stream();
        return Stream.concat(kept, added).distinct().toList();
    }
}
