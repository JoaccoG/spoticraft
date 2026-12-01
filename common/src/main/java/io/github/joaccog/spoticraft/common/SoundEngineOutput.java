package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.core.catalog.Track;
import io.github.joaccog.spoticraft.core.playback.AudioOutput;
import io.github.joaccog.spoticraft.core.playback.OutputInterruptedException;
import io.github.joaccog.spoticraft.core.playback.PlaybackStream;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * Plays streams through the game's sound engine, on the client's main thread as the engine requires. Starting a track
 * also stops the game's own music, so the two never play over each other.
 *
 * <p>The engine reads a stream a few seconds ahead of what it plays, so a track is over only once the engine lets go of
 * its sound. The entry point asks about that on every client tick. The game also stops every sound when it changes
 * worlds or reloads its sounds. A sound the engine lets go of before reading its stream to the end was cut short that
 * way, and the player carries its track on.
 */
@Singleton
final class SoundEngineOutput implements AudioOutput {
    private final PipelineSounds sounds;
    private final Preferences preferences;

    /** The sound playing now. Only the main thread touches it. */
    private @Nullable Playing playing;

    @Inject
    SoundEngineOutput(PipelineSounds sounds, Preferences preferences) {
        this.sounds = sounds;
        this.preferences = preferences;
    }

    @Override
    public CompletableFuture<Void> start(Track track, PlaybackStream stream) {
        CompletableFuture<Void> heard = new CompletableFuture<>();
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> {
            stopPlaying(client);
            client.getMusicManager().stopPlaying();
            PipelineSound sound = sounds.create(stream);
            if (preferences.current().playback().subtitles()) {
                sound.subtitle(Component.translatable("spoticraft.subtitle.playing", track.title()));
            }
            if (client.getSoundManager().play(sound) == SoundEngine.PlayResult.NOT_STARTED) {
                stream.close();
                heard.completeExceptionally(new IOException("The sound engine did not start the track"));
                return;
            }
            playing = new Playing(sound, stream, heard);
        });
        return heard;
    }

    @Override
    public void stop() {
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> stopPlaying(client));
    }

    /** Notices when the engine has played the sound out. Runs on the main thread once per client tick. */
    void tick() {
        Playing current = playing;
        SoundManager manager = Minecraft.getInstance().getSoundManager();
        if (current != null && !manager.isActive(current.sound())) {
            playing = null;
            if (current.stream().readToEnd()) {
                current.heard().complete(null);
            } else {
                current.heard().completeExceptionally(new OutputInterruptedException());
            }
        }
    }

    private void stopPlaying(Minecraft client) {
        Playing current = playing;
        if (current != null) {
            playing = null;
            client.getSoundManager().stop(current.sound());
            current.heard().complete(null);
        }
    }

    /** A sound in the engine, the stream it plays, and what completes once it has played out. */
    private record Playing(PipelineSound sound, PlaybackStream stream, CompletableFuture<Void> heard) {}
}
