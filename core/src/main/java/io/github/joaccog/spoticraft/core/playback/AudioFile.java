package io.github.joaccog.spoticraft.core.playback;

import java.io.InputStream;

/**
 * The encoded audio of a track, ready to decode. Whoever decodes it closes the content.
 *
 * @param format the encoding, named by its usual file extension, such as {@code ogg}
 * @param content the encoded bytes
 */
public record AudioFile(String format, InputStream content) {}
