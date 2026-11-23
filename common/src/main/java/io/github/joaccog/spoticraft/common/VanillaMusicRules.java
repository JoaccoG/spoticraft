package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.core.catalog.Catalog;
import io.github.joaccog.spoticraft.core.catalog.Place;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.sounds.MusicManager;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.Musics;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.attribute.BackgroundMusic;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import org.jspecify.annotations.Nullable;

/**
 * Reads where vanilla Minecraft plays its music, by the game's own rules. The title screen, the credits and the dragon
 * fight have music wherever the player is. Every other music belongs to biomes: a biome plays the music it sets, or
 * the music of its dimension when it sets none. In a world the biomes come from the world, so those of mods and data
 * packs show too. Outside a world the places come from the catalog and show without their biomes.
 */
@Singleton
public final class VanillaMusicRules {
    private final Catalog catalog;

    @Inject
    VanillaMusicRules(Catalog catalog) {
        this.catalog = catalog;
    }

    /** Each place with music, in the order the library lists places. */
    public List<PlaceMusic> places() {
        Minecraft minecraft = Minecraft.getInstance();
        Map<Place, Found> found = new TreeMap<>(Place.ORDER);
        for (Music music : List.of(Musics.MENU, Musics.CREDITS, Musics.END_BOSS)) {
            add(found, music, null);
        }
        ClientLevel level = minecraft.level;
        if (level == null) {
            for (Music music : List.of(Musics.GAME, Musics.CREATIVE, Musics.UNDER_WATER, Musics.END)) {
                add(found, music, null);
            }
            // Every biome music waits as the game's general music does.
            catalog.tracks().stream()
                    .flatMap(track -> track.places().stream())
                    .filter(place -> place instanceof Place.Biome)
                    .forEach(place -> add(found, place, Musics.GAME, null));
        } else {
            readBiomes(level.registryAccess(), found);
        }
        MusicManager.MusicFrequency frequency =
                minecraft.options.musicFrequency().get();
        return found.entrySet().stream()
                .map(entry -> {
                    MusicSilence silence = MusicSilence.of(entry.getValue().music(), frequency);
                    return new PlaceMusic(
                            entry.getKey(),
                            silence.minDelay(),
                            silence.maxDelay(),
                            entry.getValue().biomes().stream().sorted().toList());
                })
                .toList();
    }

    /** Adds the music of every biome: its survival music, its creative music and its music under water. */
    private static void readBiomes(RegistryAccess registries, Map<Place, Found> found) {
        Registry<DimensionType> dimensions = registries.lookupOrThrow(Registries.DIMENSION_TYPE);
        registries.lookupOrThrow(Registries.BIOME).listElements().forEach(biome -> {
            BackgroundMusic music = biome.value()
                    .getAttributes()
                    .applyModifier(EnvironmentAttributes.BACKGROUND_MUSIC, dimensionMusic(biome, dimensions));
            String id = biome.key().identifier().toString();
            music.defaultMusic().ifPresent(played -> add(found, played, id));
            music.creativeMusic().ifPresent(played -> add(found, played, id));
            music.underwaterMusic().ifPresent(played -> add(found, played, id));
        });
    }

    /** The music of the dimension a biome belongs to, which plays where the biome sets none. */
    private static BackgroundMusic dimensionMusic(Holder<Biome> biome, Registry<DimensionType> dimensions) {
        ResourceKey<DimensionType> dimension;
        if (biome.is(BiomeTags.IS_OVERWORLD)) {
            dimension = BuiltinDimensionTypes.OVERWORLD;
        } else if (biome.is(BiomeTags.IS_NETHER)) {
            dimension = BuiltinDimensionTypes.NETHER;
        } else if (biome.is(BiomeTags.IS_END)) {
            dimension = BuiltinDimensionTypes.END;
        } else {
            return BackgroundMusic.EMPTY;
        }
        return dimensions
                .get(dimension)
                .map(type -> type.value()
                        .attributes()
                        .applyModifier(EnvironmentAttributes.BACKGROUND_MUSIC, BackgroundMusic.EMPTY))
                .orElse(BackgroundMusic.EMPTY);
    }

    private static void add(Map<Place, Found> found, Music music, @Nullable String biome) {
        add(found, Place.of(music.sound().value().location().toString()), music, biome);
    }

    /** Adds a biome that plays a place's music, or only the place for a null biome. */
    private static void add(Map<Place, Found> found, Place place, Music music, @Nullable String biome) {
        Found entry = found.computeIfAbsent(place, key -> new Found(music, new ArrayList<>()));
        if (biome != null && !entry.biomes().contains(biome)) {
            entry.biomes().add(biome);
        }
    }

    /** The music of a place and the biomes found to play it so far. */
    private record Found(Music music, List<String> biomes) {}
}
