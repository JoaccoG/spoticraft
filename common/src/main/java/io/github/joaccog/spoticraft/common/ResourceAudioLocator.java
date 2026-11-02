package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.core.playback.AudioFile;
import io.github.joaccog.spoticraft.core.playback.AudioLocator;
import jakarta.inject.Inject;
import java.io.IOException;
import java.util.Optional;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceProvider;

/**
 * Finds the audio of tracks in the client's resources: a track's ID is the resource location of its sound file
 * (ADR-0011), so {@code minecraft:music/game/sweden} plays {@code assets/minecraft/sounds/music/game/sweden.ogg} from
 * the highest pack that has it.
 */
final class ResourceAudioLocator implements AudioLocator {
    private final ResourceProvider resources;

    @Inject
    ResourceAudioLocator(ResourceProvider resources) {
        this.resources = resources;
    }

    @Override
    public Optional<AudioFile> open(String trackId) throws IOException {
        Identifier id = Identifier.tryParse(trackId);
        if (id == null) {
            return Optional.empty();
        }
        Optional<Resource> file = resources.getResource(Sound.SOUND_LISTER.idToFile(id));
        return file.isPresent() ? Optional.of(new AudioFile("ogg", file.get().open())) : Optional.empty();
    }
}
