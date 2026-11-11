package io.github.joaccog.spoticraft.core.catalog;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * The title of a track that has no curated metadata, made from the last part of its ID. It also names a track the
 * catalog no longer has, such as one from a resource pack the player took out.
 */
public final class FallbackTitle {
    private FallbackTitle() {}

    /** Turns {@code minecraft:records/creator_music_box} into {@code Creator Music Box}. */
    public static String of(String trackId) {
        String name = trackId.substring(Math.max(trackId.lastIndexOf(':'), trackId.lastIndexOf('/')) + 1);
        return Arrays.stream(name.split("[_-]+"))
                .filter(word -> !word.isEmpty())
                .map(word -> Character.toUpperCase(word.charAt(0)) + word.substring(1))
                .collect(Collectors.joining(" "));
    }
}
