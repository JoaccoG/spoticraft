package io.github.joaccog.spoticraft.infra.context;

import io.github.joaccog.spoticraft.core.catalog.Place;
import java.util.Locale;

/**
 * Writes a place as text and reads it back: {@code situation/menu}, {@code biome/minecraft:cherry_grove},
 * {@code disc/minecraft:music_disc.cat} or {@code sound/othermod:music.forest}.
 */
final class PlaceKeys {
    private static final String SITUATION = "situation/";
    private static final String BIOME = "biome/";
    private static final String DISC = "disc/";
    private static final String SOUND = "sound/";

    private PlaceKeys() {}

    static String of(Place place) {
        return switch (place) {
            case Place.Situation situation -> SITUATION + situation.name().toLowerCase(Locale.ROOT);
            case Place.Biome biome -> BIOME + biome.id();
            case Place.MusicDisc disc -> DISC + disc.soundEvent();
            case Place.Other other -> SOUND + other.soundEvent();
        };
    }

    /** @throws IllegalArgumentException when the text names no place */
    static Place parse(String key) {
        if (key.startsWith(SITUATION)) {
            String name = key.substring(SITUATION.length()).toUpperCase(Locale.ROOT);
            try {
                return Place.Situation.valueOf(name);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("No situation is called " + key, e);
            }
        }
        if (key.startsWith(BIOME)) {
            return new Place.Biome(key.substring(BIOME.length()));
        }
        if (key.startsWith(DISC)) {
            return new Place.MusicDisc(key.substring(DISC.length()));
        }
        if (key.startsWith(SOUND)) {
            return new Place.Other(key.substring(SOUND.length()));
        }
        throw new IllegalArgumentException("No place is called " + key);
    }
}
