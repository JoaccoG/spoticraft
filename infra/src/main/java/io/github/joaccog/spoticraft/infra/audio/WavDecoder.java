package io.github.joaccog.spoticraft.infra.audio;

import io.github.joaccog.spoticraft.core.playback.PcmSource;
import io.github.joaccog.spoticraft.core.playback.TrackDecoder;
import jakarta.inject.Inject;
import java.io.IOException;
import java.io.InputStream;

/** Reads WAV files with a reader of Spoticraft's own (ADR-0012). */
public final class WavDecoder implements TrackDecoder {
    @Inject
    public WavDecoder() {}

    @Override
    public String format() {
        return "wav";
    }

    @Override
    public PcmSource decode(InputStream content) throws IOException {
        return WavSource.open(content);
    }
}
