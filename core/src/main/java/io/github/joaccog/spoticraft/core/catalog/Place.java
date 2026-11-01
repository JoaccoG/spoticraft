package io.github.joaccog.spoticraft.core.catalog;

import java.util.Comparator;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Somewhere the game plays a track. Spoticraft works it out from the sound events that use the track's file: an event
 * such as {@code minecraft:music.overworld.cherry_grove} plays in the cherry grove biome.
 */
public sealed interface Place permits Place.Situation, Place.Biome, Place.MusicDisc, Place.Other {
    /** Places in the order the library lists them: situations, biomes, music discs, then the rest. */
    Comparator<Place> ORDER = Place::compare;

    /**
     * Where the game plays the music of a sound event.
     *
     * @param soundEvent the event's ID, such as {@code minecraft:music.creative}
     */
    static Place of(String soundEvent) {
        String namespace = soundEvent.substring(0, soundEvent.indexOf(':'));
        String path = soundEvent.substring(namespace.length() + 1);
        if (namespace.equals("minecraft")) {
            Place place = vanilla(path);
            if (place != null) {
                return place;
            }
        }
        if (path.startsWith("music_disc.")) {
            return new MusicDisc(soundEvent);
        }
        return new Other(soundEvent);
    }

    /** The vanilla events: one per situation, and one per biome named after it, such as {@code music.nether.x}. */
    private static @Nullable Place vanilla(String path) {
        Place situation = switch (path) {
            case "music.menu" -> Situation.MENU;
            case "music.game" -> Situation.SURVIVAL;
            case "music.creative" -> Situation.CREATIVE;
            case "music.under_water" -> Situation.UNDER_WATER;
            case "music.end" -> Situation.END;
            case "music.dragon" -> Situation.DRAGON_FIGHT;
            case "music.credits" -> Situation.CREDITS;
            default -> null;
        };
        if (situation != null) {
            return situation;
        }
        for (String prefix : List.of("music.overworld.", "music.nether.")) {
            if (path.startsWith(prefix) && path.length() > prefix.length()) {
                return new Biome("minecraft:" + path.substring(prefix.length()));
            }
        }
        return null;
    }

    private static int compare(Place first, Place second) {
        int byKind = Integer.compare(first.rank(), second.rank());
        if (byKind != 0) {
            return byKind;
        }
        if (first instanceof Situation one && second instanceof Situation other) {
            return one.compareTo(other);
        }
        return first.key().compareTo(second.key());
    }

    private int rank() {
        return switch (this) {
            case Situation situation -> 0;
            case Biome biome -> 1;
            case MusicDisc disc -> 2;
            case Other other -> 3;
        };
    }

    private String key() {
        return switch (this) {
            case Situation situation -> situation.name();
            case Biome biome -> biome.id();
            case MusicDisc disc -> disc.soundEvent();
            case Other other -> other.soundEvent();
        };
    }

    /** A moment of the game that has its own music, wherever the player is. */
    enum Situation implements Place {
        /** The title screen. */
        MENU,
        /** Survival and adventure, where the biome has no music of its own. */
        SURVIVAL,
        /** Creative mode. */
        CREATIVE,
        /** Swimming under water. */
        UNDER_WATER,
        /** The End, while the ender dragon is gone. */
        END,
        /** The fight with the ender dragon. */
        DRAGON_FIGHT,
        /** The end credits. */
        CREDITS
    }

    /**
     * One biome, which plays the track while the player is in it.
     *
     * @param id the biome's ID, such as {@code minecraft:cherry_grove}
     */
    record Biome(String id) implements Place {}

    /**
     * A music disc, which plays the track in a jukebox.
     *
     * @param soundEvent the disc's sound event, such as {@code minecraft:music_disc.cat}
     */
    record MusicDisc(String soundEvent) implements Place {}

    /**
     * A sound event Spoticraft does not recognize, such as one that a mod adds.
     *
     * @param soundEvent the event's ID
     */
    record Other(String soundEvent) implements Place {}
}
