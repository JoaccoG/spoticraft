package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.core.collections.Playlist;
import java.util.List;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.stream.Collectors;

/** The names the player suggests for playlists. */
final class PlaylistNames {
    private PlaylistNames() {}

    /**
     * The name a new playlist gets when the player does not give one: the first numbered name no playlist has yet.
     *
     * @param numbered the name with a number, such as "My playlist #2"
     */
    static String suggested(List<Playlist> playlists, IntFunction<String> numbered) {
        Set<String> taken = playlists.stream().map(Playlist::name).collect(Collectors.toSet());
        int number = 1;
        while (taken.contains(numbered.apply(number))) {
            number++;
        }
        return numbered.apply(number);
    }
}
