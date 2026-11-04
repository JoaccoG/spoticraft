package io.github.joaccog.spoticraft.infra.audio;

import java.util.Arrays;
import java.util.OptionalLong;

/**
 * Where the pages of an Ogg file's first stream start and how far into the audio each one reaches, read from the page
 * headers alone. It lets the decoder know a track's length and jump close to a position without decoding up to it.
 */
final class OggPages {
    private static final byte[] CAPTURE = {'O', 'g', 'g', 'S'};
    private static final int HEADER = 27;
    private static final int GRANULE = 6;
    private static final int SERIAL = 14;
    private static final int SEGMENTS = 26;

    /** Where each page starts in the file. */
    private final int[] offsets;
    /** The position, in frames, that the audio reaches at the end of each page. */
    private final long[] granules;

    private OggPages(int[] offsets, long[] granules) {
        this.offsets = offsets;
        this.granules = granules;
    }

    /** Reads every page header of the file. Bytes that belong to no page are skipped. */
    static OggPages of(byte[] file) {
        int[] offsets = new int[64];
        long[] granules = new long[64];
        int count = 0;
        int serial = 0;
        int offset = find(file, 0);
        while (offset >= 0) {
            int size = size(file, offset);
            if (size < 0) {
                offset = find(file, offset + 1);
                continue;
            }
            if (count == 0) {
                serial = intAt(file, offset + SERIAL);
            }
            long granule = longAt(file, offset + GRANULE);
            // Pages where no packet ends carry -1, and pages of other streams are not this track's.
            if (granule >= 0 && intAt(file, offset + SERIAL) == serial) {
                if (count == offsets.length) {
                    offsets = Arrays.copyOf(offsets, count * 2);
                    granules = Arrays.copyOf(granules, count * 2);
                }
                offsets[count] = offset;
                granules[count] = granule;
                count++;
            }
            offset = find(file, offset + size);
        }
        return new OggPages(Arrays.copyOf(offsets, count), Arrays.copyOf(granules, count));
    }

    /** The track's length in frames: the position its last page reaches. */
    OptionalLong length() {
        return granules.length == 0 ? OptionalLong.empty() : OptionalLong.of(granules[granules.length - 1]);
    }

    /** The last page whose audio ends at or before {@code frame}, or -1 when there is none. */
    int lastEndingBy(long frame) {
        int found = -1;
        for (int page = 0; page < granules.length && granules[page] <= frame; page++) {
            found = page;
        }
        return found;
    }

    int offset(int page) {
        return offsets[page];
    }

    long granule(int page) {
        return granules[page];
    }

    /** The size of the page that starts at {@code offset}, or -1 when no whole page starts there. */
    private static int size(byte[] file, int offset) {
        if (offset + HEADER > file.length) {
            return -1;
        }
        int segments = file[offset + SEGMENTS] & 0xFF;
        if (offset + HEADER + segments > file.length) {
            return -1;
        }
        int size = HEADER + segments;
        for (int segment = 0; segment < segments; segment++) {
            size += file[offset + HEADER + segment] & 0xFF;
        }
        return offset + size > file.length ? -1 : size;
    }

    /** The next place from {@code from} where a page may start, or -1. */
    private static int find(byte[] file, int from) {
        for (int offset = from; offset + CAPTURE.length <= file.length; offset++) {
            if (file[offset] == CAPTURE[0]
                    && file[offset + 1] == CAPTURE[1]
                    && file[offset + 2] == CAPTURE[2]
                    && file[offset + 3] == CAPTURE[3]) {
                return offset;
            }
        }
        return -1;
    }

    private static int intAt(byte[] file, int offset) {
        return (file[offset] & 0xFF)
                | (file[offset + 1] & 0xFF) << 8
                | (file[offset + 2] & 0xFF) << 16
                | (file[offset + 3] & 0xFF) << 24;
    }

    private static long longAt(byte[] file, int offset) {
        return (intAt(file, offset) & 0xFFFFFFFFL) | (long) intAt(file, offset + 4) << 32;
    }
}
