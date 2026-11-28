package io.github.joaccog.spoticraft.infra.tags;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;

/**
 * Reads Vorbis comments, the tags of Ogg and FLAC files: a list of {@code NAME=value} entries. A name may appear more
 * than once, such as one {@code ARTIST} per artist. A picture comes as a FLAC picture block in base64.
 */
final class VorbisComments {
    private VorbisComments() {}

    /** Reads the comments that start at {@code at}, after which a vendor string comes first. */
    static void read(byte[] data, int at, FileTags tags) {
        int cursor = at;
        if (cursor + 4 > data.length) {
            return;
        }
        cursor += 4 + (int) Bytes.littleEndian(data, cursor, 4);
        if (cursor < 0 || cursor + 4 > data.length) {
            return;
        }
        long count = Bytes.littleEndian(data, cursor, 4);
        cursor += 4;
        for (long entry = 0; entry < count && cursor + 4 <= data.length; entry++) {
            long length = Bytes.littleEndian(data, cursor, 4);
            cursor += 4;
            if (length > data.length - cursor) {
                return;
            }
            comment(new String(data, cursor, (int) length, StandardCharsets.UTF_8), tags);
            cursor += (int) length;
        }
    }

    private static void comment(String comment, FileTags tags) {
        int equals = comment.indexOf('=');
        if (equals <= 0) {
            return;
        }
        String value = comment.substring(equals + 1);
        switch (comment.substring(0, equals).toUpperCase(Locale.ROOT)) {
            case "TITLE" -> tags.title(value);
            case "ARTIST" -> tags.artist(value);
            case "ALBUM" -> tags.album(value);
            case "DATE", "YEAR", "ORIGINALDATE" -> tags.date(value);
            case "TRACKNUMBER" -> tags.number(value);
            case "METADATA_BLOCK_PICTURE" -> {
                try {
                    FlacPicture.read(Base64.getMimeDecoder().decode(value), tags);
                } catch (IllegalArgumentException notBase64) {
                    // A picture that does not decode is left out.
                }
            }
            default -> {}
        }
    }
}
