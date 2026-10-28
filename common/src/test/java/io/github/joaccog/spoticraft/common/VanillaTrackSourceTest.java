package io.github.joaccog.spoticraft.common;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.api.source.SourceTrack;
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
import net.minecraft.server.packs.repository.KnownPack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VanillaTrackSourceTest {
    private static final KnownPack VANILLA = new KnownPack(KnownPack.VANILLA_NAMESPACE, "core", "26.3");

    private final VanillaTrackSource source = new VanillaTrackSource();

    @TempDir
    Path vanilla;

    @TempDir
    Path resourcePack;

    @Test
    void findsTheSoundtrackAndTheMusicDiscs() throws IOException {
        addFiles(vanilla, "minecraft/sounds/music/game/clark.ogg", "minecraft/sounds/music/menu/mutation.ogg");
        addFiles(vanilla, "minecraft/sounds/records/cat.ogg");

        assertThat(scan())
                .containsExactly(
                        track("minecraft:music/game/clark"),
                        track("minecraft:music/menu/mutation"),
                        track("minecraft:records/cat"));
    }

    @Test
    void skipsOtherSoundsAndOtherFiles() throws IOException {
        addFiles(vanilla, "minecraft/sounds/ambient/cave/cave1.ogg", "minecraft/sounds/music/game/notes.txt");

        assertThat(scan()).isEmpty();
    }

    @Test
    void keepsVanillaMusicThatAResourcePackReplaces() throws IOException {
        addFiles(vanilla, "minecraft/sounds/music/game/clark.ogg");
        addFiles(resourcePack, "minecraft/sounds/music/game/clark.ogg");

        assertThat(scan()).containsExactly(track("minecraft:music/game/clark"));
    }

    @Test
    void leavesMusicThatOnlyAResourcePackAddsToOtherSources() throws IOException {
        addFiles(resourcePack, "minecraft/sounds/music/game/extra.ogg", "othermod/sounds/music/boss.ogg");

        assertThat(scan()).isEmpty();
    }

    @Test
    void providesWhatTheLastScanFound() throws IOException {
        addFiles(vanilla, "minecraft/sounds/records/cat.ogg");

        assertThat(source.tracks()).isEmpty();
        source.update(scan());

        assertThat(source.tracks()).containsExactly(track("minecraft:records/cat"));
    }

    private List<SourceTrack> scan() {
        List<PackResources> packs = List.of(
                new PathPackResources(pack("vanilla", Optional.of(VANILLA)), vanilla),
                new PathPackResources(pack("file/music.zip", Optional.empty()), resourcePack));
        try (var resources = new MultiPackResourceManager(PackType.CLIENT_RESOURCES, packs)) {
            return source.scan(resources);
        }
    }

    private static PackLocationInfo pack(String id, Optional<KnownPack> knownPack) {
        return new PackLocationInfo(id, Component.literal(id), PackSource.BUILT_IN, knownPack);
    }

    private static void addFiles(Path pack, String... files) throws IOException {
        for (String file : files) {
            Path path = pack.resolve("assets").resolve(file);
            Files.createDirectories(path.getParent());
            Files.writeString(path, "");
        }
    }

    private static SourceTrack track(String id) {
        return new SourceTrack(id);
    }
}
