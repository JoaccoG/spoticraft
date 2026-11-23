package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.core.catalog.Place;
import java.util.List;

/**
 * Where and how vanilla Minecraft plays the music of one place.
 *
 * @param minDelay the shortest silence between its tracks, in game ticks, as the music frequency allows it
 * @param maxDelay the longest silence between its tracks, in game ticks, as the music frequency allows it
 * @param biomes the IDs of the biomes that play it, such as {@code minecraft:cherry_grove}, or none outside a world
 */
public record PlaceMusic(Place place, int minDelay, int maxDelay, List<String> biomes) {
    public PlaceMusic {
        biomes = List.copyOf(biomes);
    }
}
