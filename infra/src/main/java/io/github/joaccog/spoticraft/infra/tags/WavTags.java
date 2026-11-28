package io.github.joaccog.spoticraft.infra.tags;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

/**
 * Reads the tags of a WAV file: the {@code INFO} list, and an ID3v2 tag in an {@code id3} chunk, which some taggers
 * write instead. The chunks may come before or after the samples, so it walks every chunk and skips the samples.
 */
final class WavTags {
    private WavTags() {}

    static void read(InputStream in, FileTags tags) throws IOException {
        byte[] riff = in.readNBytes(12);
        if (riff.length < 12
                || !new String(riff, 0, 4, StandardCharsets.US_ASCII).equals("RIFF")
                || !new String(riff, 8, 4, StandardCharsets.US_ASCII).equals("WAVE")) {
            throw new IOException("Not a WAV file");
        }
        while (true) {
            byte[] header = in.readNBytes(8);
            if (header.length < 8) {
                return;
            }
            String id = new String(header, 0, 4, StandardCharsets.US_ASCII);
            long size = Bytes.littleEndian(header, 4, 4);
            long padded = size + (size & 1);
            switch (id) {
                case "LIST" -> list(Bytes.read(in, padded), tags);
                case "id3 ", "ID3 " -> {
                    InputStream tag = new ByteArrayInputStream(Bytes.read(in, padded));
                    byte[] start = tag.readNBytes(Id3Tags.HEADER);
                    if (Id3Tags.starts(start)) {
                        Id3Tags.read(start, tag, tags);
                    }
                }
                default -> {
                    long skipped = in.skip(padded);
                    if (skipped < padded) {
                        in.skipNBytes(padded - skipped);
                    }
                }
            }
        }
    }

    private static void list(byte[] list, FileTags tags) {
        if (list.length < 4 || !new String(list, 0, 4, StandardCharsets.US_ASCII).equals("INFO")) {
            return;
        }
        int at = 4;
        while (at + 8 <= list.length) {
            String id = new String(list, at, 4, StandardCharsets.US_ASCII);
            int size = (int) Bytes.littleEndian(list, at + 4, 4);
            int start = at + 8;
            if (size < 0 || start + size > list.length) {
                return;
            }
            String value = text(list, start, size);
            switch (id) {
                case "INAM" -> tags.title(value);
                case "IART" -> tags.artist(value);
                case "IPRD" -> tags.album(value);
                case "ICRD" -> tags.date(value);
                case "ITRK", "IPRT" -> tags.number(value);
                default -> {}
            }
            at = start + size + (size & 1);
        }
    }

    /** INFO text has no set encoding. Most taggers write UTF-8, and the rest write Latin-1. */
    private static String text(byte[] bytes, int at, int size) {
        int end = at;
        while (end < at + size && bytes[end] != 0) {
            end++;
        }
        ByteBuffer text = ByteBuffer.wrap(bytes, at, end - at);
        try {
            return StandardCharsets.UTF_8
                    .newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .decode(text)
                    .toString();
        } catch (CharacterCodingException notUtf8) {
            return new String(bytes, at, end - at, StandardCharsets.ISO_8859_1);
        }
    }
}
