package io.github.joaccog.spoticraft.infra.audio;

import io.github.joaccog.spoticraft.core.playback.PcmSource;
import io.github.joaccog.spoticraft.core.playback.TrackDecoder;
import jakarta.inject.Inject;
import java.io.IOException;
import java.io.InputStream;

/** Decodes FLAC with the decoder of Project Nayuki (ADR-0012). */
public final class FlacDecoder implements TrackDecoder {
    @Inject
    public FlacDecoder() {}

    @Override
    public String format() {
        return "flac";
    }

    @Override
    public PcmSource decode(InputStream content) throws IOException {
        return FlacSource.open(content);
    }
}
