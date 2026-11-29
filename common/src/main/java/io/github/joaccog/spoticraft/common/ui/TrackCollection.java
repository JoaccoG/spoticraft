package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.core.catalog.Album;
import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.catalog.Composer;
import io.github.joaccog.spoticraft.core.catalog.Track;
import io.github.joaccog.spoticraft.core.insights.RecentTrack;
import io.github.joaccog.spoticraft.infra.sources.ImportedMusic;
import java.time.Instant;
import java.util.List;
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

    /** One of Spoticraft's mixes: the tracks its collection tag picks, in the library's order. */
    record OfMix(Mix mix) implements TrackCollection {
        @Override
        public boolean exists(LibraryState state) {
            return true;
        }

        @Override
        public Component title(LibraryState state) {
            return mix.title();
        }

        @Override
        public List<String> tracks(LibraryState state) {
            return state.albums().stream()
                    .flatMap(group -> group.tracks().stream())
                    .filter(track ->
                            track.tags().stream().anyMatch(tag -> tag.id().equals(mix.tagId())))
                    .map(Track::id)
                    .toList();
        }

        @Override
        public Component empty() {
            return Component.translatable("spoticraft.player.mix.empty");
        }

        @Override
        public @Nullable Component removeLabel() {
            return null;
        }

        @Override
        public LibraryIntent remove(int place, String trackId) {
            throw new UnsupportedOperationException("A mix keeps the tracks the dataset picked");
        }

        @Override
        public boolean reorderable() {
            return false;
        }

        @Override
        public LibraryIntent move(int from, int to, String trackId) {
            throw new UnsupportedOperationException("A mix keeps the library's order");
        }
    }

    /** The tracks of one composer, album after album in the library's order. */
    record OfComposer(String composerId) implements TrackCollection {
        @Override
        public boolean exists(LibraryState state) {
            return composer(state) != null;
        }

        @Override
        public Component title(LibraryState state) {
            Composer composer = composer(state);
            return composer == null ? Component.empty() : Component.literal(composer.name());
        }

        @Override
        public List<String> tracks(LibraryState state) {
            return state.albums().stream()
                    .flatMap(group -> group.tracks().stream())
                    .filter(this::includes)
                    .map(Track::id)
                    .toList();
        }

        /** Whether the composer made a track. */
        boolean includes(Track track) {
            return track.composers().stream().anyMatch(composer -> composer.id().equals(composerId));
        }

        @Override
        public Component empty() {
            return Component.translatable("spoticraft.player.composer.empty");
        }

        @Override
        public @Nullable Component removeLabel() {
            return null;
        }

        @Override
        public LibraryIntent remove(int place, String trackId) {
            throw new UnsupportedOperationException("A composer keeps their tracks");
        }

        @Override
        public boolean reorderable() {
            return false;
        }

        @Override
        public LibraryIntent move(int from, int to, String trackId) {
            throw new UnsupportedOperationException("A composer's tracks keep the library's order");
        }

        private @Nullable Composer composer(LibraryState state) {
            return state.albums().stream()
                    .flatMap(group -> group.tracks().stream())
                    .flatMap(track -> track.composers().stream())
                    .filter(composer -> composer.id().equals(composerId))
                    .findFirst()
                    .orElse(null);
        }
    }

    /** The tracks of one album, in the album's order. */
    record OfAlbum(String albumId) implements TrackCollection {
        @Override
        public boolean exists(LibraryState state) {
            return group(state) != null;
        }

        @Override
        public Component title(LibraryState state) {
            AlbumGroup group = group(state);
            Album album = group == null ? null : group.album();
            return album == null ? Component.empty() : Component.literal(album.title());
        }

        @Override
        public List<String> tracks(LibraryState state) {
            AlbumGroup group = group(state);
            return group == null
                    ? List.of()
                    : group.tracks().stream().map(Track::id).toList();
        }

        @Override
        public Component empty() {
            return Component.translatable("spoticraft.player.album.empty");
        }

        @Override
        public @Nullable Component removeLabel() {
            return null;
        }

        @Override
        public LibraryIntent remove(int place, String trackId) {
            throw new UnsupportedOperationException("An album keeps its tracks");
        }

        @Override
        public boolean reorderable() {
            return false;
        }

        @Override
        public LibraryIntent move(int from, int to, String trackId) {
            throw new UnsupportedOperationException("An album keeps its order");
        }

        private @Nullable AlbumGroup group(LibraryState state) {
            for (AlbumGroup group : state.albums()) {
                Album album = group.album();
                if (album != null && album.id().equals(albumId)) {
                    return group;
                }
            }
            return null;
        }
    }

    /** The music the player imported, in the library's order. */
    record YourMusic() implements TrackCollection {
        @Override
        public boolean exists(LibraryState state) {
            return true;
        }

        @Override
        public Component title(LibraryState state) {
            return Component.translatable("spoticraft.player.your_music");
        }

        @Override
        public List<String> tracks(LibraryState state) {
            return state.albums().stream()
                    .flatMap(group -> group.tracks().stream())
                    .filter(track -> track.source().equals(ImportedMusic.SOURCE_ID))
                    .map(Track::id)
                    .toList();
        }

        @Override
        public Component empty() {
            return Component.translatable("spoticraft.player.your_music.empty");
        }

        @Override
        public @Nullable Component removeLabel() {
            return null;
        }

        @Override
        public LibraryIntent remove(int place, String trackId) {
            throw new UnsupportedOperationException("Imported music is deleted from the track menu");
        }

        @Override
        public boolean reorderable() {
            return false;
        }

        @Override
        public LibraryIntent move(int from, int to, String trackId) {
            throw new UnsupportedOperationException("Imported music keeps the library's order");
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
