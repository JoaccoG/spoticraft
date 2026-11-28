package io.github.joaccog.spoticraft.infra.tags;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;

/** Reads a FLAC picture block, which FLAC files carry as metadata and Ogg files inside a Vorbis comment. */
final class FlacPicture {
    /** The width, height, color depth and color count that come before the picture's bytes. */
    private static final int DIMENSIONS = 16;

    private FlacPicture() {}

    static void read(byte[] block, FileTags tags) {
        if (block.length < 8) {
            return;
        }
        int type = Bytes.bigEndian(block, 0, 4);
        int mimeLength = Bytes.bigEndian(block, 4, 4);
        int at = 8;
        if (mimeLength < 0 || at + mimeLength + 4 > block.length) {
            return;
        }
        String mimeType = new String(block, at, mimeLength, StandardCharsets.US_ASCII).toLowerCase(Locale.ROOT);
        at += mimeLength;
        int descriptionLength = Bytes.bigEndian(block, at, 4);
        at += 4;
        if (descriptionLength < 0 || at + descriptionLength + DIMENSIONS + 4 > block.length) {
            return;
        }
        at += descriptionLength + DIMENSIONS;
        int length = Bytes.bigEndian(block, at, 4);
        at += 4;
        if (length < 0 || at + length > block.length) {
            return;
        }
        tags.picture(type, mimeType, Arrays.copyOfRange(block, at, at + length));
    }
}
