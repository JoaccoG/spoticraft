package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.api.source.SourceTrack;
import io.github.joaccog.spoticraft.api.source.TrackSource;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.List;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.server.packs.repository.KnownPack;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * The music that ships with the game: the soundtrack, the music discs and the menu, credits, End and underwater
 * music. It is every sound file the vanilla pack has under {@code sounds/music} and {@code sounds/records}.
 */
@Singleton
final class VanillaTrackSource implements TrackSource {
    private static final List<String> MUSIC_FOLDERS = List.of("sounds/music", "sounds/records");

    private volatile List<SourceTrack> tracks = List.of();

    @Inject
    VanillaTrackSource() {}

    @Override
    public String id() {
        return "minecraft";
    }

    @Override
    public List<SourceTrack> tracks() {
        return tracks;
    }

    /**
     * Finds the vanilla music in the given resources. A file that a resource pack replaces is still vanilla music,
     * and keeps its ID (ADR-0011). A file that only a resource pack adds belongs to another source.
     */
    List<SourceTrack> scan(ResourceManager resources) {
        return MUSIC_FOLDERS.stream()
                .flatMap(folder ->
                        resources.listResourceStacks(folder, Sound.SOUND_LISTER::extensionMatches).entrySet().stream())
                .filter(file -> file.getValue().stream().anyMatch(VanillaTrackSource::isVanilla))
                .map(file -> Sound.SOUND_LISTER.fileToId(file.getKey()).toString())
                .sorted()
                .map(SourceTrack::new)
                .toList();
    }

    /** Replaces the tracks this source provides with the ones a {@link #scan} found. */
    void update(List<SourceTrack> scanned) {
        tracks = List.copyOf(scanned);
    }

    private static boolean isVanilla(Resource resource) {
        return resource.knownPackInfo().filter(KnownPack::isVanilla).isPresent();
    }
}
