package io.github.joaccog.spoticraft.core.playback;

import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Turns a track into a stream of processed PCM for the sound engine (ADR-0006). Every track takes the same path: a
 * locator finds its encoded audio, the decoder of its format decodes it, and the DSP chain processes it, all on
 * Spoticraft's audio threads.
 */
@Singleton
public final class AudioPipeline {
    /** How long the sound engine waits for the audio thread before it gives up on a track. */
    private static final Duration PATIENCE = Duration.ofSeconds(5);

    private final Set<AudioLocator> locators;
    private final Map<String, TrackDecoder> decoders;
    private final DspChain dsp;
    private final Executor worker;

    @Inject
    public AudioPipeline(
            Set<AudioLocator> locators, Set<TrackDecoder> decoders, DspChain dsp, @AudioWorker Executor worker) {
        this.locators = locators;
        this.decoders = decoders.stream().collect(Collectors.toMap(TrackDecoder::format, Function.identity()));
        this.dsp = dsp;
        this.worker = worker;
    }

    /**
     * Starts decoding a track on an audio thread. The future fails with an {@link IOException} when no locator has the
     * track's audio, no decoder reads its format, or the decoder cannot read it.
     */
    public CompletableFuture<PlaybackStream> open(String trackId) {
        return CompletableFuture.supplyAsync(
                () -> {
                    try {
                        return start(trackId);
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                },
                worker);
    }

    private PlaybackStream start(String trackId) throws IOException {
        AudioFile file = locate(trackId);
        TrackDecoder decoder = decoders.get(file.format());
        if (decoder == null) {
            file.content().close();
            throw new IOException("No decoder reads the format " + file.format() + " of " + trackId);
        }
        PcmSource source;
        try {
            source = decoder.decode(file.content());
        } catch (IOException | RuntimeException e) {
            file.content().close();
            throw e;
        }
        try {
            AudioStage.Processor processor = dsp.start(source.format());
            PlaybackStream stream = new PlaybackStream(trackId, source.format(), PATIENCE);
            worker.execute(() -> stream.fill(source, processor));
            return stream;
        } catch (RuntimeException e) {
            source.close();
            throw e;
        }
    }

    private AudioFile locate(String trackId) throws IOException {
        for (AudioLocator locator : locators) {
            Optional<AudioFile> file = locator.open(trackId);
            if (file.isPresent()) {
                return file.get();
            }
        }
        throw new IOException("No audio found for " + trackId);
    }
}
