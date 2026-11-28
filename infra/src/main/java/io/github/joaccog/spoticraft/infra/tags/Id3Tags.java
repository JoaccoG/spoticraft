package io.github.joaccog.spoticraft.infra.tags;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Reads an ID3v2 tag, versions 2.2, 2.3 and 2.4, from the start of a file. It reads the title, artists, album, year,
 * track number and pictures. Compressed and encrypted frames are left out.
 */
final class Id3Tags {
    static final int HEADER = 10;
    private static final int UNSYNCHRONISED = 0x80;
    private static final int EXTENDED_HEADER = 0x40;

    private Id3Tags() {}

    /** Whether a header of {@link #HEADER} bytes starts an ID3v2 tag. */
    static boolean starts(byte[] header) {
        return header.length >= HEADER && header[0] == 'I' && header[1] == 'D' && header[2] == '3';
    }

    /** Reads the tag whose header was just read from {@code in}, and the rest of the tag after it. */
    static void read(byte[] header, InputStream in, FileTags tags) throws IOException {
        int major = header[3];
        int flags = header[5] & 0xFF;
        byte[] body = Bytes.read(in, Bytes.syncsafe(header, 6));
        if (major < 2 || major > 4) {
            return;
        }
        if (major < 4 && (flags & UNSYNCHRONISED) != 0) {
            body = resynchronise(body);
        }
        int at = 0;
        if ((flags & EXTENDED_HEADER) != 0 && body.length >= 4) {
            at = major == 4 ? Bytes.syncsafe(body, 0) : 4 + Bytes.bigEndian(body, 0, 4);
        }
        int idLength = major == 2 ? 3 : 4;
        int frameHeader = major == 2 ? 6 : 10;
        while (at >= 0 && at + frameHeader <= body.length && body[at] != 0) {
            String id = new String(body, at, idLength, StandardCharsets.ISO_8859_1);
            int size = switch (major) {
                case 2 -> Bytes.bigEndian(body, at + 3, 3);
                case 3 -> Bytes.bigEndian(body, at + 4, 4);
                default -> Bytes.syncsafe(body, at + 4);
            };
            int format = major == 2 ? 0 : body[at + 9] & 0xFF;
            int start = at + frameHeader;
            if (size < 0 || start + size > body.length) {
                return;
            }
            byte[] data = Arrays.copyOfRange(body, start, start + size);
            at = start + size;
            if ((major == 3 && (format & 0xC0) != 0) || (major == 4 && (format & 0x0C) != 0)) {
                continue;
            }
            if (major == 4 && (format & 0x01) != 0) {
                data = Arrays.copyOfRange(data, Math.min(4, data.length), data.length);
            }
            if (major == 4 && (format & 0x02) != 0) {
                data = resynchronise(data);
            }
            frame(id, data, tags);
        }
    }

    private static void frame(String id, byte[] data, FileTags tags) {
        if (data.length == 0) {
            return;
        }
        switch (id) {
            case "TIT2", "TT2" -> texts(data).forEach(tags::title);
            case "TPE1", "TP1" -> texts(data).forEach(tags::artist);
            case "TALB", "TAL" -> texts(data).forEach(tags::album);
            case "TDRC", "TYER", "TYE", "TDOR", "TORY" -> texts(data).forEach(tags::date);
            case "TRCK", "TRK" -> texts(data).forEach(tags::number);
            case "APIC" -> picture(data, tags);
            case "PIC" -> oldPicture(data, tags);
            default -> {}
        }
    }

    /** The values of a text frame. Version 2.4 separates several values with a null character. */
    private static List<String> texts(byte[] data) {
        String text = new String(data, 1, data.length - 1, charset(data[0]));
        List<String> values = new ArrayList<>();
        int start = 0;
        while (start <= text.length()) {
            int end = text.indexOf(0, start);
            String value = text.substring(start, end < 0 ? text.length() : end);
            if (!value.isEmpty()) {
                values.add(value);
            }
            if (end < 0) {
                break;
            }
            start = end + 1;
        }
        return values;
    }

    private static void picture(byte[] data, FileTags tags) {
        int mimeEnd = indexOfZero(data, 1, 1);
        if (mimeEnd < 0 || mimeEnd + 2 > data.length) {
            return;
        }
        String mimeType = new String(data, 1, mimeEnd - 1, StandardCharsets.ISO_8859_1).toLowerCase(Locale.ROOT);
        int type = data[mimeEnd + 1] & 0xFF;
        int width = data[0] == 1 || data[0] == 2 ? 2 : 1;
        int descriptionEnd = indexOfZero(data, mimeEnd + 2, width);
        if (descriptionEnd < 0) {
            return;
        }
        tags.picture(type, mimeType, Arrays.copyOfRange(data, descriptionEnd + width, data.length));
    }

    /** A picture of version 2.2, which names its format in three letters such as {@code PNG}. */
    private static void oldPicture(byte[] data, FileTags tags) {
        if (data.length < 6) {
            return;
        }
        String format = new String(data, 1, 3, StandardCharsets.ISO_8859_1).toLowerCase(Locale.ROOT);
        int type = data[4] & 0xFF;
        int width = data[0] == 1 || data[0] == 2 ? 2 : 1;
        int descriptionEnd = indexOfZero(data, 5, width);
        if (descriptionEnd < 0) {
            return;
        }
        String mimeType = format.equals("jpg") ? "image/jpeg" : "image/" + format;
        tags.picture(type, mimeType, Arrays.copyOfRange(data, descriptionEnd + width, data.length));
    }

    /** Where the next null character of {@code width} bytes starts, from {@code from}, or -1. */
    private static int indexOfZero(byte[] data, int from, int width) {
        for (int at = from; at + width <= data.length; at += width) {
            if (data[at] == 0 && (width == 1 || data[at + 1] == 0)) {
                return at;
            }
        }
        return -1;
    }

    private static Charset charset(byte encoding) {
        return switch (encoding) {
            case 1 -> StandardCharsets.UTF_16;
            case 2 -> StandardCharsets.UTF_16BE;
            case 3 -> StandardCharsets.UTF_8;
            default -> StandardCharsets.ISO_8859_1;
        };
    }

    /** Undoes the unsynchronisation of a tag, which writes a zero byte after every 0xFF byte. */
    private static byte[] resynchronise(byte[] data) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(data.length);
        for (int at = 0; at < data.length; at++) {
            out.write(data[at]);
            if ((data[at] & 0xFF) == 0xFF && at + 1 < data.length && data[at + 1] == 0) {
                at++;
            }
        }
        return out.toByteArray();
    }
}
