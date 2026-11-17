package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.core.catalog.Place;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/** The name of a place where the game plays music, as the player reads it. */
final class PlaceNames {
    private PlaceNames() {}

    static Component of(Place place) {
        return switch (place) {
            case Place.Situation situation ->
                Component.translatable(
                        "spoticraft.player.place." + situation.name().toLowerCase(Locale.ROOT));
            // The game names its biomes, in every language it speaks.
            case Place.Biome biome -> Component.translatable(biomeKey(biome.id()));
            case Place.MusicDisc disc -> Component.translatable("spoticraft.player.place.music_disc");
            case Place.Other other -> Component.literal(other.soundEvent());
        };
    }

    /** Turns {@code minecraft:cherry_grove} into {@code biome.minecraft.cherry_grove}. */
    private static String biomeKey(String id) {
        return "biome." + id.replace(':', '.');
    }
}
