package io.github.joaccog.spoticraft.infra.audio;

import io.github.joaccog.spoticraft.core.playback.PcmSource;
import io.github.joaccog.spoticraft.core.playback.TrackDecoder;
import jakarta.inject.Inject;
import java.io.IOException;
import java.io.InputStream;

/**
 * Decodes Ogg Vorbis, the format of every sound file in Minecraft, with the JOrbis library that the game ships. The mod
 * uses the game's copy at runtime and bundles none of its own.
 */
public final class OggVorbisDecoder implements TrackDecoder {
    @Inject
    public OggVorbisDecoder() {}

    @Override
    public String format() {
        return "ogg";
    }

    @Override
    public PcmSource decode(InputStream content) throws IOException {
        try (content) {
            return new OggVorbisSource(content.readAllBytes());
        }
    }
}
