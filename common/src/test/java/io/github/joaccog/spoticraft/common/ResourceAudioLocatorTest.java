package io.github.joaccog.spoticraft.common;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.core.playback.AudioFile;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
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

class ResourceAudioLocatorTest {
    @TempDir
    Path game;

    @TempDir
    Path resourcePack;

    @Test
    void opensTheSoundFileOfATrackFromTheHighestPack() throws IOException {
        write(game, "minecraft", "music/game/sweden", "vanilla");
        write(resourcePack, "minecraft", "music/game/sweden", "replaced");

        try (var resources = resources()) {
            AudioFile file = new ResourceAudioLocator(resources)
                    .open("minecraft:music/game/sweden")
                    .orElseThrow();

            assertThat(file.format()).isEqualTo("ogg");
            assertThat(content(file)).isEqualTo("replaced");
        }
    }

    @Test
    void opensTheSoundFilesOfAnyNamespace() throws IOException {
        write(resourcePack, "othermod", "records/storm", "storm");

        try (var resources = resources()) {
            assertThat(new ResourceAudioLocator(resources).open("othermod:records/storm"))
                    .map(ResourceAudioLocatorTest::content)
                    .contains("storm");
        }
    }

    @Test
    void findsNothingForTracksWithoutASoundFile() throws IOException {
        try (var resources = resources()) {
            ResourceAudioLocator locator = new ResourceAudioLocator(resources);

            assertThat(locator.open("minecraft:music/game/missing")).isEmpty();
            assertThat(locator.open("not a track")).isEmpty();
        }
    }

    private MultiPackResourceManager resources() {
        List<PackResources> packs = List.of(
                new PathPackResources(pack("vanilla"), game),
                new PathPackResources(pack("file/pack.zip"), resourcePack));
        return new MultiPackResourceManager(PackType.CLIENT_RESOURCES, packs);
    }

    private static PackLocationInfo pack(String id) {
        return new PackLocationInfo(id, Component.literal(id), PackSource.DEFAULT, Optional.empty());
    }

    private static void write(Path pack, String namespace, String sound, String content) throws IOException {
        Path path = pack.resolve("assets").resolve(namespace).resolve("sounds").resolve(sound + ".ogg");
        Files.createDirectories(path.getParent());
        Files.writeString(path, content);
    }

    private static String content(AudioFile file) {
        try (InputStream content = file.content()) {
            return new String(content.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }
}
