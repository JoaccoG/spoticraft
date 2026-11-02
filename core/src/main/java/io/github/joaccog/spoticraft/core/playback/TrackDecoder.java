package io.github.joaccog.spoticraft.core.playback;

import java.io.IOException;
import java.io.InputStream;

/** Decodes one audio format into PCM (ADR-0006). */
public interface TrackDecoder {
    /** The format it decodes, named like {@link AudioFile#format()}. */
    String format();

    /** Starts decoding. The source it returns owns {@code content} and closes it. */
    PcmSource decode(InputStream content) throws IOException;
}
