package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.core.catalog.Place;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

/** The name of a place where the game plays music, as the player reads it. */
final class PlaceNames {
    private PlaceNames() {}

    static Component of(Place place) {
        return switch (place) {
            case Place.Situation situation ->
                Component.translatable(
                        "spoticraft.player.place." + situation.name().toLowerCase(Locale.ROOT));
            case Place.Biome biome -> biomeName(biome.id());
            case Place.MusicDisc disc -> Component.translatable("spoticraft.player.place.music_disc");
            case Place.Other other -> Component.literal(other.soundEvent());
        };
    }

    /**
     * The game names its biomes in every language it speaks. A music named after no biome, such as the old growth
     * taiga's music shared by its two biomes, reads as its ID: {@code old_growth_taiga} as "Old Growth Taiga".
     */
    private static Component biomeName(String id) {
        String key = "biome." + id.replace(':', '.');
        if (Language.getInstance().has(key)) {
            return Component.translatable(key);
        }
        String path = id.substring(id.indexOf(':') + 1);
        return Component.literal(Arrays.stream(path.split("_"))
                .filter(word -> !word.isEmpty())
                .map(word -> Character.toUpperCase(word.charAt(0)) + word.substring(1))
                .collect(Collectors.joining(" ")));
    }
}
