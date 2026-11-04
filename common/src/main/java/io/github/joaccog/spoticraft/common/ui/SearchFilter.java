package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.core.catalog.Album;
import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.catalog.Composer;
import io.github.joaccog.spoticraft.core.catalog.Tag;
import io.github.joaccog.spoticraft.core.catalog.TagKind;
import io.github.joaccog.spoticraft.core.catalog.Track;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

/**
 * The search box's filter: a track matches when its title, a composer, its album or one of its moods contains every
 * word typed, in any case. Fuzzy matching and filters by kind come with the library search (#19).
 */
final class SearchFilter {
    private SearchFilter() {}

    /** The groups with only their matching tracks, leaving out the groups with none. */
    static List<AlbumGroup> apply(List<AlbumGroup> groups, String query) {
        List<String> words = words(query);
        if (words.isEmpty()) {
            return groups;
        }
        List<AlbumGroup> matching = new ArrayList<>();
        for (AlbumGroup group : groups) {
            List<Track> tracks = group.tracks().stream()
                    .filter(track -> matches(text(track, group.album()), words))
                    .toList();
            if (!tracks.isEmpty()) {
                matching.add(new AlbumGroup(group.album(), tracks));
            }
        }
        return List.copyOf(matching);
    }

    private static List<String> words(String query) {
        return List.of(query.toLowerCase(Locale.ROOT).trim().split("\\s+")).stream()
                .filter(word -> !word.isEmpty())
                .toList();
    }

    private static boolean matches(String text, List<String> words) {
        return words.stream().allMatch(text::contains);
    }

    private static String text(Track track, @Nullable Album album) {
        StringBuilder text = new StringBuilder(track.title());
        track.composers().stream()
                .map(Composer::name)
                .forEach(name -> text.append(' ').append(name));
        if (album != null) {
            text.append(' ').append(album.title());
        }
        track.tags().stream()
                .filter(tag -> tag.kind() == TagKind.MOOD)
                .map(Tag::id)
                .forEach(mood -> text.append(' ').append(mood));
        return text.toString().toLowerCase(Locale.ROOT);
    }
}
