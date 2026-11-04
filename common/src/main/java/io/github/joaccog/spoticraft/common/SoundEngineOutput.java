package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.core.catalog.Track;
import io.github.joaccog.spoticraft.core.playback.AudioOutput;
import io.github.joaccog.spoticraft.core.playback.PlaybackStream;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import org.jspecify.annotations.Nullable;

/**
 * Plays streams through the game's sound engine, on the client's main thread as the engine requires. Starting a track
 * also stops the game's own music, so the two never play over each other.
 */
@Singleton
final class SoundEngineOutput implements AudioOutput {
    private final PipelineSounds sounds;

    /** The sound playing now. Only the main thread touches it. */
    private @Nullable PipelineSound playing;

    @Inject
    SoundEngineOutput(PipelineSounds sounds) {
        this.sounds = sounds;
    }

    @Override
    public CompletableFuture<Void> start(Track track, PlaybackStream stream) {
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            stopPlaying(client);
            client.getMusicManager().stopPlaying();
            PipelineSound sound = sounds.create(stream);
            playing = sound;
            client.getSoundManager().play(sound);
        });
        return stream.whenEnded();
    }

    @Override
    public void stop() {
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> stopPlaying(client));
    }

    private void stopPlaying(Minecraft client) {
        PipelineSound sound = playing;
        if (sound != null) {
            playing = null;
            client.getSoundManager().stop(sound);
        }
    }
}
