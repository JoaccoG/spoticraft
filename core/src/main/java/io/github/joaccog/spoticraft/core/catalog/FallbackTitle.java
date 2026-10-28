package io.github.joaccog.spoticraft.core.catalog;

import java.util.Arrays;
import java.util.stream.Collectors;

/** The title of a track that has no curated metadata, made from the last part of its ID. */
final class FallbackTitle {
    private FallbackTitle() {}

    /** Turns {@code minecraft:records/creator_music_box} into {@code Creator Music Box}. */
    static String of(String trackId) {
        String name = trackId.substring(Math.max(trackId.lastIndexOf(':'), trackId.lastIndexOf('/')) + 1);
        return Arrays.stream(name.split("[_-]+"))
                .filter(word -> !word.isEmpty())
                .map(word -> Character.toUpperCase(word.charAt(0)) + word.substring(1))
                .collect(Collectors.joining(" "));
    }
}
