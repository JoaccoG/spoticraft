package io.github.joaccog.spoticraft.neoforge;

import io.github.joaccog.spoticraft.common.PipelineSound;
import io.github.joaccog.spoticraft.core.playback.PlaybackStream;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;

/** Hands its stream to the sound engine through the {@code getStream} hook NeoForge adds to {@code SoundInstance}. */
final class NeoForgePipelineSound extends PipelineSound {
    NeoForgePipelineSound(PlaybackStream stream) {
        super(stream);
    }

    @Override
    public CompletableFuture<AudioStream> getStream(SoundBufferLibrary soundBuffers, Sound sound, boolean looping) {
        return CompletableFuture.completedFuture(audioStream());
    }
}
