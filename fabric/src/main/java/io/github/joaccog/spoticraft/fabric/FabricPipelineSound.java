package io.github.joaccog.spoticraft.fabric;

import io.github.joaccog.spoticraft.common.PipelineSound;
import io.github.joaccog.spoticraft.core.playback.PlaybackStream;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.resources.Identifier;

/** Hands its stream to the sound engine through Fabric API's {@code FabricSoundInstance}. */
final class FabricPipelineSound extends PipelineSound {
    FabricPipelineSound(PlaybackStream stream) {
        super(stream);
    }

    @Override
    public CompletableFuture<AudioStream> getAudioStream(
            SoundBufferLibrary library, Identifier id, boolean repeatInstantly) {
        return CompletableFuture.completedFuture(audioStream());
    }
}
