package io.github.joaccog.spoticraft.infra.tags;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;

/** Reads numbers out of the bytes of a tag. */
final class Bytes {
    /** The most bytes of tags it reads from one file, so a broken size never fills the memory. */
    static final int MAX_TAG = 16 << 20;

    private Bytes() {}

    static int bigEndian(byte[] bytes, int at, int size) {
        int value = 0;
        for (int i = 0; i < size; i++) {
            value = (value << 8) | (bytes[at + i] & 0xFF);
        }
        return value;
    }

    static long littleEndian(byte[] bytes, int at, int size) {
        long value = 0;
        for (int i = 0; i < size; i++) {
            value |= (long) (bytes[at + i] & 0xFF) << (8 * i);
        }
        return value;
    }

    /** A number of 28 bits written in four bytes of 7 bits each, as ID3 writes sizes. */
    static int syncsafe(byte[] bytes, int at) {
        int value = 0;
        for (int i = 0; i < 4; i++) {
            value = (value << 7) | (bytes[at + i] & 0x7F);
        }
        return value;
    }

    /** Reads exactly {@code size} bytes, refusing a size beyond {@link #MAX_TAG}. */
    static byte[] read(InputStream in, long size) throws IOException {
        if (size < 0 || size > MAX_TAG) {
            throw new IOException("A tag claims " + size + " bytes");
        }
        byte[] bytes = in.readNBytes((int) size);
        if (bytes.length < size) {
            throw new EOFException("The file ends inside its tags");
        }
        return bytes;
    }
}
