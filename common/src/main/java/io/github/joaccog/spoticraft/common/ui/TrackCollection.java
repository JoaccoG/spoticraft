package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.core.catalog.Place;
import io.github.joaccog.spoticraft.core.catalog.Track;
import io.github.joaccog.spoticraft.core.collections.Playlist;
import io.github.joaccog.spoticraft.core.context.PlaylistUse;
import io.github.joaccog.spoticraft.core.insights.RecentTrack;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * A list of tracks the listener keeps, as the main panel shows it, and what can be done with its tracks there. Each
 * kind of collection says how its tracks are taken out and whether the listener can put them in another order.
 */
sealed interface TrackCollection {
    /** Whether the state still has it: a deleted playlist is gone. */
    boolean exists(LibraryState state);

    /** Its name, as the main panel's title. */
    Component title(LibraryState state);

    /** The IDs of its tracks, in order, as the state has them. */
    List<String> tracks(LibraryState state);

    /** What the list says while the collection is empty. */
    Component empty();

    /** What the cross at the end of a hovered track says, or null when the collection shows no cross. */
    @Nullable
    Component removeLabel();

    /**
     * What the cross does to a track.
     *
     * @param place where the track shows, from 0
     */
    LibraryIntent remove(int place, String trackId);

    /**
     * What the cross of one track says, or null when that track shows no cross. Most collections give every track the
     * same cross.
     *
     * @param place where the track shows, from 0
     */
    default @Nullable Component removeLabel(LibraryState state, int place, String trackId) {
        return removeLabel();
    }

    /**
     * What the cross of one track does.
     *
     * @param place where the track shows, from 0
     */
    default LibraryIntent remove(LibraryState state, int place, String trackId) {
        return remove(place, trackId);
    }

    /**
     * A heading to show above the track at a place, or null.
     *
     * @param place where the track shows, from 0
     */
    default @Nullable Component headingBefore(LibraryState state, int place) {
        return null;
    }

    /**
     * Whether a track shows faint, as one the collection holds but does not play.
     *
     * @param place where the track shows, from 0
     */
    default boolean faint(LibraryState state, int place, String trackId) {
        return false;
    }

    /** Whether its last column shows when each track played, in place of the moods. */
    default boolean showsPlayed() {
        return false;
    }

    /**
     * When the track at a place last played, for a collection that {@link #showsPlayed()}, or null.
     *
     * @param place where the track shows, from 0
     */
    default @Nullable Instant playedAt(LibraryState state, int place) {
        return null;
    }

    /** Whether the listener can drag its tracks to another place, rather than it keeping an order of its own. */
    boolean reorderable();

    /**
     * Moves a track to another place. Only a {@link #reorderable()} collection is asked.
     *
     * @param from where the track shows, from 0
     * @param to where it goes, as a place in the list once it is out of the way
     */
    LibraryIntent move(int from, int to, String trackId);

    /** One of the listener's playlists. */
    record OfPlaylist(String playlistId) implements TrackCollection {
        @Override
        public boolean exists(LibraryState state) {
            return state.playlist(playlistId).isPresent();
        }

        @Override
        public Component title(LibraryState state) {
            return Component.literal(
                    state.playlist(playlistId).map(playlist -> playlist.name()).orElse(""));
        }

        @Override
        public List<String> tracks(LibraryState state) {
            return state.playlist(playlistId).map(playlist -> playlist.tracks()).orElse(List.of());
        }

        @Override
        public Component empty() {
            return Component.translatable("spoticraft.player.playlist.empty");
        }

        @Override
        public Component removeLabel() {
            return Component.translatable("spoticraft.player.playlist.remove");
        }

        @Override
        public LibraryIntent remove(int place, String trackId) {
            return new LibraryIntent.RemoveFromPlaylist(playlistId, place, trackId);
        }

        @Override
        public boolean reorderable() {
            return true;
        }

        @Override
        public LibraryIntent move(int from, int to, String trackId) {
            return new LibraryIntent.MovePlaylistTrack(playlistId, from, to, trackId);
        }
    }

    /** The tracks the listener likes, in the order they set. */
    record Liked() implements TrackCollection {
        @Override
        public boolean exists(LibraryState state) {
            return true;
        }

        @Override
        public Component title(LibraryState state) {
            return Component.translatable("spoticraft.player.liked");
        }

        @Override
        public List<String> tracks(LibraryState state) {
            return state.liked();
        }

        @Override
        public Component empty() {
            return Component.translatable("spoticraft.player.liked.empty");
        }

        /** A liked track's heart takes its like back, so it needs no cross. */
        @Override
        public @Nullable Component removeLabel() {
            return null;
        }

        @Override
        public LibraryIntent remove(int place, String trackId) {
            return new LibraryIntent.Unlike(trackId);
        }

        @Override
        public boolean reorderable() {
            return true;
        }

        @Override
        public LibraryIntent move(int from, int to, String trackId) {
            return new LibraryIntent.MoveLiked(from, to, trackId);
        }
    }

    /** The tracks the listener never wants to hear, the latest first. Their cross lets them play again. */
    record NeverPlayed() implements TrackCollection {
        @Override
        public boolean exists(LibraryState state) {
            return true;
        }

        @Override
        public Component title(LibraryState state) {
            return Component.translatable("spoticraft.player.never_play");
        }

        @Override
        public List<String> tracks(LibraryState state) {
            return state.neverPlay();
        }

        @Override
        public Component empty() {
            return Component.translatable("spoticraft.player.never_play.empty");
        }

        @Override
        public Component removeLabel() {
            return Component.translatable("spoticraft.player.menu.allow");
        }

        @Override
        public LibraryIntent remove(int place, String trackId) {
            return new LibraryIntent.Allow(trackId);
        }

        @Override
        public boolean reorderable() {
            return false;
        }

        @Override
        public LibraryIntent move(int from, int to, String trackId) {
            throw new UnsupportedOperationException("The never-play list keeps the latest first");
        }
    }

    /**
     * The tracks vanilla Minecraft plays in one place, in the library's order, then the tracks of the playlist the
     * listener gave the place under its name. The place's own tracks it does not play show faint, and their cross
     * leaves them out or brings them back.
     */
    record OfPlace(Place place) implements TrackCollection {
        @Override
        public boolean exists(LibraryState state) {
            return true;
        }

        @Override
        public Component title(LibraryState state) {
            return PlaceNames.of(place);
        }

        @Override
        public List<String> tracks(LibraryState state) {
            List<String> own = own(state);
            Playlist playlist = playlist(state);
            return playlist == null
                    ? own
                    : Stream.concat(own.stream(), playlist.tracks().stream()).toList();
        }

        /** The IDs of the tracks the place plays now, as the listener changed it. */
        List<String> plays(LibraryState state) {
            Playlist playlist = playlist(state);
            return state.adjustment(place).tracks(own(state), playlist == null ? null : playlist.tracks());
        }

        /** The IDs of the tracks vanilla plays in the place. */
        private List<String> own(LibraryState state) {
            return state.albums().stream()
                    .flatMap(group -> group.tracks().stream())
                    .filter(track -> track.places().contains(place))
                    .map(Track::id)
                    .toList();
        }

        /** The playlist the listener gave the place, unless it has none or the playlist is gone. */
        private @Nullable Playlist playlist(LibraryState state) {
            String playlistId = state.adjustment(place).playlistId();
            return playlistId == null ? null : state.playlist(playlistId).orElse(null);
        }

        private boolean playsOnly(LibraryState state) {
            Playlist playlist = playlist(state);
            return state.adjustment(place).playsOnly(playlist == null ? null : playlist.tracks());
        }

        @Override
        public @Nullable Component headingBefore(LibraryState state, int at) {
            Playlist playlist = playlist(state);
            if (playlist == null || at != own(state).size()) {
                return null;
            }
            String key = state.adjustment(place).use() == PlaylistUse.ONLY
                    ? "spoticraft.player.place.heading.only"
                    : "spoticraft.player.place.heading.add";
            return Component.translatable(key, playlist.name());
        }

        @Override
        public boolean faint(LibraryState state, int at, String trackId) {
            return at < own(state).size() && (state.adjustment(place).leavesOut(trackId) || playsOnly(state));
        }

        @Override
        public @Nullable Component removeLabel(LibraryState state, int at, String trackId) {
            if (at >= own(state).size() || playsOnly(state)) {
                return null;
            }
            return Component.translatable(
                    state.adjustment(place).leavesOut(trackId)
                            ? "spoticraft.player.place.bring_back"
                            : "spoticraft.player.place.leave_out");
        }

        @Override
        public LibraryIntent remove(LibraryState state, int at, String trackId) {
            return state.adjustment(place).leavesOut(trackId)
                    ? new LibraryIntent.BringBack(place, trackId)
                    : new LibraryIntent.LeaveOut(place, trackId);
        }

        @Override
        public Component empty() {
            return Component.translatable("spoticraft.player.place.empty");
        }

        @Override
        public @Nullable Component removeLabel() {
            return null;
        }

        @Override
        public LibraryIntent remove(int at, String trackId) {
            throw new UnsupportedOperationException("The cross of a place's track depends on the state");
        }

        @Override
        public boolean reorderable() {
            return false;
        }

        @Override
        public LibraryIntent move(int from, int to, String trackId) {
            throw new UnsupportedOperationException("The tracks of a place keep the library's order");
        }
    }

    /** The tracks played lately, each once, the latest first, with when each played. */
    record Recent() implements TrackCollection {
        @Override
        public boolean exists(LibraryState state) {
            return true;
        }

        @Override
        public Component title(LibraryState state) {
            return Component.translatable("spoticraft.player.recent");
        }

        @Override
        public List<String> tracks(LibraryState state) {
            return state.recent().stream().map(RecentTrack::trackId).toList();
        }

        @Override
        public Component empty() {
            return Component.translatable("spoticraft.player.recent.empty");
        }

        @Override
        public @Nullable Component removeLabel() {
            return null;
        }

        @Override
        public LibraryIntent remove(int place, String trackId) {
            throw new UnsupportedOperationException("The tracks played lately stay in the history");
        }

        @Override
        public boolean showsPlayed() {
            return true;
        }

        @Override
        public Instant playedAt(LibraryState state, int place) {
            return state.recent().get(place).lastPlayed();
        }

        @Override
        public boolean reorderable() {
            return false;
        }

        @Override
        public LibraryIntent move(int from, int to, String trackId) {
            throw new UnsupportedOperationException("The tracks played lately keep the latest first");
        }
    }
}
