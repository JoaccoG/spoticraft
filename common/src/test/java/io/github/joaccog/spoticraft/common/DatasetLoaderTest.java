package io.github.joaccog.spoticraft.common;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.core.catalog.Composer;
import io.github.joaccog.spoticraft.core.catalog.Tag;
import io.github.joaccog.spoticraft.core.catalog.TagKind;
import io.github.joaccog.spoticraft.core.catalog.TrackMetadata;
import io.github.joaccog.spoticraft.infra.dataset.GsonDatasetParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DatasetLoaderTest {
    private static final String SWEDEN = "minecraft:music/game/sweden";

    private final DatasetLoader loader = new DatasetLoader(new GsonDatasetParser());

    @TempDir
    Path mod;

    @TempDir
    Path resourcePack;

    @Test
    void loadsNothingWithoutDatasetFiles() {
        DatasetLoader.Loaded loaded = load();

        assertThat(loaded.dataset().size()).isZero();
        assertThat(loaded.problems()).isEmpty();
    }

    @Test
    void loadsTheDatasetTheModShips() throws IOException {
        write(mod, "composers.json", composers("c418", "C418"));
        write(mod, "tags.json", tags("calm", "Calm"));
        write(mod, "albums/volume-alpha.json", album("Minecraft - Volume Alpha", List.of("c418"), List.of("calm")));

        assertThat(load().dataset().track(SWEDEN)).hasValueSatisfying(track -> {
            assertThat(track.album().title()).isEqualTo("Minecraft - Volume Alpha");
            assertThat(track.composers()).containsExactly(new Composer("c418", "C418"));
            assertThat(track.tags()).containsExactly(new Tag("calm", TagKind.MOOD, "Calm", "Calm music"));
        });
    }

    @Test
    void addsTheComposersAndTagsOfAResourcePackToTheModsOnes() throws IOException {
        write(mod, "composers.json", composers("c418", "C418"));
        write(mod, "tags.json", tags("calm", "Calm"));
        write(resourcePack, "composers.json", composers("lena-raine", "Lena Raine"));
        write(resourcePack, "tags.json", tags("calm", "Peaceful"));
        write(resourcePack, "albums/volume-alpha.json", album("Pack Album", List.of("lena-raine"), List.of("calm")));

        assertThat(load().dataset().track(SWEDEN)).hasValueSatisfying(track -> {
            assertThat(track.composers()).containsExactly(new Composer("lena-raine", "Lena Raine"));
            assertThat(track.tags()).containsExactly(new Tag("calm", TagKind.MOOD, "Peaceful", "Peaceful music"));
        });
    }

    @Test
    void letsAResourcePackReplaceAnAlbum() throws IOException {
        write(mod, "composers.json", composers("c418", "C418"));
        write(mod, "albums/volume-alpha.json", album("Minecraft - Volume Alpha", List.of("c418"), List.of()));
        write(resourcePack, "albums/volume-alpha.json", album("Volume Alpha (Remastered)", List.of("c418"), List.of()));

        assertThat(load().dataset().track(SWEDEN))
                .map(track -> track.album().title())
                .contains("Volume Alpha (Remastered)");
    }

    @Test
    void skipsABrokenFileAndKeepsTheRest() throws IOException {
        write(mod, "composers.json", composers("c418", "C418"));
        write(mod, "albums/volume-alpha.json", album("Minecraft - Volume Alpha", List.of("c418"), List.of()));
        write(resourcePack, "composers.json", "{\"schemaVersion\": 1}");

        DatasetLoader.Loaded loaded = load();

        assertThat(loaded.dataset().track(SWEDEN))
                .map(TrackMetadata::composers)
                .contains(List.of(new Composer("c418", "C418")));
        assertThat(loaded.problems())
                .containsExactly("spoticraft:dataset/composers.json in file/pack.zip: /composers: is missing");
    }

    @Test
    void reportsReferencesItHadToLeaveOut() throws IOException {
        write(mod, "albums/volume-alpha.json", album("Minecraft - Volume Alpha", List.of("c418"), List.of()));

        assertThat(load().problems()).containsExactly("volume-alpha refers to the unknown composer c418");
    }

    @Test
    void readsAlbumsOnlyFromSpoticraftsNamespace() throws IOException {
        Path elsewhere = resourcePack.resolve("assets/othermod/dataset/albums/volume-alpha.json");
        Files.createDirectories(elsewhere.getParent());
        Files.writeString(elsewhere, album("Minecraft - Volume Alpha", List.of(), List.of()));

        assertThat(load().dataset().size()).isZero();
    }

    private DatasetLoader.Loaded load() {
        List<PackResources> packs = List.of(
                new PathPackResources(pack("mod/spoticraft"), mod),
                new PathPackResources(pack("file/pack.zip"), resourcePack));
        try (var resources = new MultiPackResourceManager(PackType.CLIENT_RESOURCES, packs)) {
            return loader.load(resources);
        }
    }

    private static PackLocationInfo pack(String id) {
        return new PackLocationInfo(id, Component.literal(id), PackSource.DEFAULT, Optional.empty());
    }

    private static void write(Path pack, String file, String json) throws IOException {
        Path path = pack.resolve("assets/spoticraft/dataset").resolve(file);
        Files.createDirectories(path.getParent());
        Files.writeString(path, json);
    }

    private static String composers(String id, String name) {
        return """
                {"schemaVersion": 1, "composers": [{"id": "%s", "name": "%s"}]}
                """.formatted(id, name);
    }

    private static String tags(String id, String name) {
        return """
                {"schemaVersion": 1, "tags": [{"id": "%s", "kind": "mood", "name": "%s", "description": "%s music"}]}
                """.formatted(id, name, name);
    }

    private static String album(String title, List<String> composers, List<String> tags) {
        return """
                {"schemaVersion": 1, "id": "volume-alpha", "title": "%s", "year": 2011, "composers": %s,
                 "tracks": [{"id": "%s", "title": "Sweden", "gameVersion": "Alpha v1.0.4", "tags": %s}]}
                """.formatted(title, array(composers), SWEDEN, array(tags));
    }

    private static String array(List<String> values) {
        return values.stream().map(value -> "\"" + value + "\"").collect(Collectors.joining(", ", "[", "]"));
    }
}
