package io.github.joaccog.spoticraft.common;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.core.catalog.Place;
import io.github.joaccog.spoticraft.core.catalog.Placements;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SoundEventLoaderTest {
    private static final String SWEDEN = "minecraft:music/game/sweden";
    private static final String ARIA_MATH = "minecraft:music/game/creative/aria_math";

    private final SoundEventLoader loader = new SoundEventLoader();

    @TempDir
    Path game;

    @TempDir
    Path resourcePack;

    @Test
    void readsTheFilesAndNestedEventsOfEverySoundEvent() throws IOException {
        write(game, "minecraft", """
                {
                  "music.game": {"sounds": [{"name": "music/game/sweden", "stream": true}]},
                  "music.creative": {"sounds": [{"name": "music.game", "type": "event"}, "music/game/creative/aria_math"]},
                  "block.stone.break": {"sounds": ["dig/stone1"]}
                }
                """);

        Placements placements = load();

        assertThat(placements.of(SWEDEN)).containsExactly(Place.Situation.SURVIVAL, Place.Situation.CREATIVE);
        assertThat(placements.of(ARIA_MATH)).containsExactly(Place.Situation.CREATIVE);
        assertThat(placements.of("minecraft:dig/stone1"))
                .containsExactly(new Place.Other("minecraft:block.stone.break"));
    }

    @Test
    void letsAHigherPackAddToAnEventOrReplaceIt() throws IOException {
        write(game, "minecraft", """
                {"music.menu": {"sounds": ["music/game/sweden"]}, "music.end": {"sounds": ["music/game/sweden"]}}
                """);
        write(resourcePack, "minecraft", """
                {
                  "music.menu": {"sounds": ["music/game/creative/aria_math"]},
                  "music.end": {"replace": true, "sounds": ["music/game/creative/aria_math"]}
                }
                """);

        Placements placements = load();

        assertThat(placements.of(SWEDEN)).containsExactly(Place.Situation.MENU);
        assertThat(placements.of(ARIA_MATH)).containsExactly(Place.Situation.MENU, Place.Situation.END);
    }

    @Test
    void readsTheSoundEventsOfEveryNamespace() throws IOException {
        write(resourcePack, "othermod", """
                {"music_disc.storm": {"sounds": ["othermod:records/storm", "records/storm"]}}
                """);

        Placements placements = load();

        assertThat(placements.of("othermod:records/storm"))
                .containsExactly(new Place.MusicDisc("othermod:music_disc.storm"));
        assertThat(placements.of("minecraft:records/storm"))
                .as("a file without a namespace is a minecraft file, as in the game")
                .containsExactly(new Place.MusicDisc("othermod:music_disc.storm"));
    }

    @Test
    void skipsAFileItCannotReadAndKeepsTheRest() throws IOException {
        write(game, "minecraft", """
                {"music.menu": {"sounds": ["music/game/sweden"]}}
                """);
        write(resourcePack, "minecraft", "{\"music.menu\": ");

        assertThat(load().of(SWEDEN)).containsExactly(Place.Situation.MENU);
    }

    private Placements load() {
        List<PackResources> packs = List.of(
                new PathPackResources(pack("vanilla"), game),
                new PathPackResources(pack("file/pack.zip"), resourcePack));
        try (var resources = new MultiPackResourceManager(PackType.CLIENT_RESOURCES, packs)) {
            return loader.load(resources);
        }
    }

    private static PackLocationInfo pack(String id) {
        return new PackLocationInfo(id, Component.literal(id), PackSource.DEFAULT, Optional.empty());
    }

    private static void write(Path pack, String namespace, String json) throws IOException {
        Path path = pack.resolve("assets").resolve(namespace).resolve("sounds.json");
        Files.createDirectories(path.getParent());
        Files.writeString(path, json);
    }
}
