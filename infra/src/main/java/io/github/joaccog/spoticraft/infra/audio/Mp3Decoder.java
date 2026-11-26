package io.github.joaccog.spoticraft.infra.audio;

import io.github.joaccog.spoticraft.core.playback.PcmSource;
import io.github.joaccog.spoticraft.core.playback.TrackDecoder;
import jakarta.inject.Inject;
import java.io.IOException;
import java.io.InputStream;

/** Decodes MP3 with JLayer (ADR-0012). */
public final class Mp3Decoder implements TrackDecoder {
    @Inject
    public Mp3Decoder() {}

    @Override
    public String format() {
        return "mp3";
    }

    @Override
    public PcmSource decode(InputStream content) throws IOException {
        try (content) {
            return new Mp3Source(content.readAllBytes());
        }
    }
}
