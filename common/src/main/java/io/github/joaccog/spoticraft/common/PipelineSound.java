package io.github.joaccog.spoticraft.common;

import io.github.joaccog.spoticraft.core.playback.PlaybackStream;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.valueproviders.ConstantFloat;

/**
 * A track playing through Spoticraft's audio pipeline (ADR-0006). It plays like the game's music: in the music
 * category, from no position, at the volume of the music slider. Its audio comes from a {@link PlaybackStream} instead
 * of a sound file, and each loader hands that stream to the sound engine in its own way.
 */
public class PipelineSound extends AbstractSoundInstance {
    private static final Identifier ID = Identifier.fromNamespaceAndPath(Spoticraft.MOD_ID, "player");
    private static final int ATTENUATION_DISTANCE = 16;

    private final PlaybackStream stream;

    public PipelineSound(PlaybackStream stream) {
        super(ID, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
        this.stream = stream;
        this.relative = true;
        this.attenuation = Attenuation.NONE;
    }

    /** Describes itself as a streamed sound, so it needs no entry in any {@code sounds.json}. */
    @Override
    public WeighedSoundEvents getOrResolve(SoundManager soundManager) {
        WeighedSoundEvents events = new WeighedSoundEvents(ID, null);
        Sound streamed = new Sound(
                ID, ConstantFloat.of(1), ConstantFloat.of(1), 1, Sound.Type.FILE, true, false, ATTENUATION_DISTANCE);
        events.addSound(streamed);
        this.sound = streamed;
        this.soundEvent = events;
        return events;
    }

    /** Starts even with the music slider at zero, so the track keeps going when the player turns it up. */
    @Override
    public boolean canStartSilent() {
        return true;
    }

    /** The audio the sound engine plays in place of a sound file. */
    public final AudioStream audioStream() {
        return new PipelineAudioStream(stream);
    }
}
