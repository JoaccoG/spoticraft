package io.github.joaccog.spoticraft.common;

import dagger.Binds;
import dagger.Module;
import dagger.multibindings.IntoSet;
import dagger.multibindings.Multibinds;
import io.github.joaccog.spoticraft.core.playback.AudioLocator;
import io.github.joaccog.spoticraft.core.playback.AudioOutput;
import io.github.joaccog.spoticraft.core.playback.AudioStage;
import io.github.joaccog.spoticraft.core.playback.AudioWorker;
import io.github.joaccog.spoticraft.core.playback.TrackDecoder;
import io.github.joaccog.spoticraft.infra.audio.FlacDecoder;
import io.github.joaccog.spoticraft.infra.audio.Mp3Decoder;
import io.github.joaccog.spoticraft.infra.audio.OggVorbisDecoder;
import io.github.joaccog.spoticraft.infra.audio.WavDecoder;
import io.github.joaccog.spoticraft.infra.sources.ImportedMusic;
import java.util.Set;
import java.util.concurrent.Executor;
import net.minecraft.server.packs.resources.ResourceProvider;

/**
 * The audio pipeline and its way into the game's sound engine (ADR-0006). Every platform's component includes this
 * module, and binds the {@link PipelineSounds} of its loader.
 */
@Module
public interface AudioModule {
    @Binds
    @IntoSet
    AudioLocator resourceAudio(ResourceAudioLocator locator);

    @Binds
    @IntoSet
    AudioLocator importedAudio(ImportedMusic music);

    @Binds
    @IntoSet
    TrackDecoder oggVorbis(OggVorbisDecoder decoder);

    @Binds
    @IntoSet
    TrackDecoder wav(WavDecoder decoder);

    @Binds
    @IntoSet
    TrackDecoder mp3(Mp3Decoder decoder);

    @Binds
    @IntoSet
    TrackDecoder flac(FlacDecoder decoder);

    /** No stage yet: normalization and the equalizer join the chain later. */
    @Multibinds
    Set<AudioStage> stages();

    @Binds
    AudioOutput output(SoundEngineOutput output);

    @Binds
    @AudioWorker
    Executor audioWorker(AudioWorkers workers);

    @Binds
    ResourceProvider resources(ClientResources resources);
}
