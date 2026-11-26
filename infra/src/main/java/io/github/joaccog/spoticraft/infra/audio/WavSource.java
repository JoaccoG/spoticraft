package io.github.joaccog.spoticraft.infra.audio;

import io.github.joaccog.spoticraft.core.playback.AudioFormat;
import io.github.joaccog.spoticraft.core.playback.PcmSource;
import java.io.BufferedInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.OptionalLong;

/**
 * The samples of a WAV file, read from the file as they are asked for. It reads integer PCM of 8, 16, 24 and 32 bits
 * and 32-bit float samples, in the plain format and in the extensible one. Skipping jumps over the bytes without
 * reading them.
 */
final class WavSource implements PcmSource {
    private static final int PCM = 1;
    private static final int IEEE_FLOAT = 3;
    private static final int EXTENSIBLE = 0xFFFE;
    /** A data size some writers leave when they stream a file and never go back to fill it in. */
    private static final long UNKNOWN_SIZE = 0xFFFF_FFFFL;

    private final InputStream content;
    private final AudioFormat format;
    private final Encoding encoding;
    private final int bytesPerSample;
    private final int frameBytes;
    private final long lengthFrames;
    private byte[] buffer = new byte[0];
    private long readFrames;

    private WavSource(InputStream content, Header header) {
        this.content = content;
        this.format = header.format();
        this.encoding = header.encoding();
        this.bytesPerSample = header.bitsPerSample() / Byte.SIZE;
        this.frameBytes = header.frameBytes();
        this.lengthFrames = header.dataBytes() == Long.MAX_VALUE ? Long.MAX_VALUE : header.dataBytes() / frameBytes;
    }

    /** Reads the header of a WAV file up to its samples. The source it returns owns {@code content}. */
    static WavSource open(InputStream content) throws IOException {
        InputStream buffered = new BufferedInputStream(content);
        try {
            return new WavSource(buffered, Header.read(buffered));
        } catch (IOException | RuntimeException problem) {
            buffered.close();
            throw problem;
        }
    }

    @Override
    public AudioFormat format() {
        return format;
    }

    @Override
    public OptionalLong length() {
        return lengthFrames == Long.MAX_VALUE ? OptionalLong.empty() : OptionalLong.of(lengthFrames);
    }

    @Override
    public int read(float[] samples, int offset, int length) throws IOException {
        int channels = format.channels();
        int frames = (int) Math.min(length / channels, lengthFrames - readFrames);
        if (frames <= 0) {
            return -1;
        }
        int wanted = frames * frameBytes;
        if (buffer.length < wanted) {
            buffer = new byte[wanted];
        }
        int got = content.readNBytes(buffer, 0, wanted);
        int whole = got / frameBytes;
        if (whole == 0) {
            return -1;
        }
        int sampleCount = whole * channels;
        for (int sample = 0; sample < sampleCount; sample++) {
            samples[offset + sample] = encoding.decode(buffer, sample * bytesPerSample, bytesPerSample);
        }
        readFrames += whole;
        return sampleCount;
    }

    @Override
    public void skip(long frames) throws IOException {
        long target = Math.min(Math.max(frames, 0), lengthFrames - readFrames);
        long bytes = target > Long.MAX_VALUE / frameBytes ? Long.MAX_VALUE : target * frameBytes;
        long skipped = 0;
        while (skipped < bytes) {
            long step = content.skip(bytes - skipped);
            if (step <= 0) {
                if (content.read() < 0) {
                    break;
                }
                step = 1;
            }
            skipped += step;
        }
        readFrames += skipped / frameBytes;
    }

    @Override
    public void close() throws IOException {
        content.close();
    }

    /** How the bytes of one sample turn into a float from -1 to 1. */
    private enum Encoding {
        UNSIGNED {
            @Override
            float decode(byte[] bytes, int at, int size) {
                return ((bytes[at] & 0xFF) - 128) / 128f;
            }
        },
        SIGNED {
            @Override
            float decode(byte[] bytes, int at, int size) {
                int value = 0;
                for (int i = 0; i < size; i++) {
                    value |= (bytes[at + i] & 0xFF) << (Byte.SIZE * i);
                }
                int shift = Integer.SIZE - size * Byte.SIZE;
                return (float) ((value << shift) / -(double) Integer.MIN_VALUE);
            }
        },
        FLOAT {
            @Override
            float decode(byte[] bytes, int at, int size) {
                int bits = (bytes[at] & 0xFF)
                        | (bytes[at + 1] & 0xFF) << 8
                        | (bytes[at + 2] & 0xFF) << 16
                        | (bytes[at + 3] & 0xFF) << 24;
                return Math.clamp(Float.intBitsToFloat(bits), -1f, 1f);
            }
        };

        abstract float decode(byte[] bytes, int at, int size);
    }

    /**
     * What a WAV file says about its samples.
     *
     * @param dataBytes how many bytes of samples follow, or {@link Long#MAX_VALUE} when the file does not say
     */
    private record Header(AudioFormat format, Encoding encoding, int bitsPerSample, int frameBytes, long dataBytes) {
        static Header read(InputStream in) throws IOException {
            if (!"RIFF".equals(fourCc(in))) {
                throw new IOException("Not a WAV file");
            }
            littleEndian(in, 4);
            if (!"WAVE".equals(fourCc(in))) {
                throw new IOException("Not a WAV file");
            }
            int tag = -1;
            int channels = 0;
            int sampleRate = 0;
            int bits = 0;
            int frameBytes = 0;
            while (true) {
                String id = fourCc(in);
                long size = littleEndian(in, 4);
                if (id.equals("fmt ")) {
                    tag = (int) littleEndian(in, 2);
                    channels = (int) littleEndian(in, 2);
                    sampleRate = (int) littleEndian(in, 4);
                    littleEndian(in, 4);
                    frameBytes = (int) littleEndian(in, 2);
                    bits = (int) littleEndian(in, 2);
                    long read = 16;
                    if (tag == EXTENSIBLE && size >= 40) {
                        littleEndian(in, 2);
                        littleEndian(in, 2);
                        littleEndian(in, 4);
                        tag = (int) littleEndian(in, 2);
                        read += 10;
                    }
                    skipFully(in, padded(size) - read);
                } else if (id.equals("data")) {
                    if (tag < 0) {
                        throw new IOException("The WAV file has its samples before their format");
                    }
                    Encoding encoding = encoding(tag, bits);
                    if (channels <= 0 || sampleRate <= 0 || frameBytes != channels * bits / Byte.SIZE) {
                        throw new IOException("The WAV file has a broken format");
                    }
                    long dataBytes = size == UNKNOWN_SIZE || size == 0 ? Long.MAX_VALUE : size;
                    return new Header(new AudioFormat(sampleRate, channels), encoding, bits, frameBytes, dataBytes);
                } else {
                    skipFully(in, padded(size));
                }
            }
        }

        private static Encoding encoding(int tag, int bits) throws IOException {
            if (tag == PCM && bits == 8) {
                return Encoding.UNSIGNED;
            }
            if (tag == PCM && (bits == 16 || bits == 24 || bits == 32)) {
                return Encoding.SIGNED;
            }
            if (tag == IEEE_FLOAT && bits == 32) {
                return Encoding.FLOAT;
            }
            throw new IOException("Spoticraft cannot read WAV samples of format " + tag + " with " + bits + " bits");
        }

        /** Chunks start at even offsets, so a chunk of odd size is followed by one byte of padding. */
        private static long padded(long size) {
            return size + (size & 1);
        }

        private static String fourCc(InputStream in) throws IOException {
            byte[] id = in.readNBytes(4);
            if (id.length < 4) {
                throw new IOException("The WAV file ends before its samples");
            }
            return new String(id, StandardCharsets.US_ASCII);
        }

        private static long littleEndian(InputStream in, int size) throws IOException {
            long value = 0;
            for (int i = 0; i < size; i++) {
                int read = in.read();
                if (read < 0) {
                    throw new IOException("The WAV file ends before its samples");
                }
                value |= (long) read << (Byte.SIZE * i);
            }
            return value;
        }

        private static void skipFully(InputStream in, long bytes) throws IOException {
            try {
                in.skipNBytes(bytes);
            } catch (EOFException end) {
                throw new IOException("The WAV file ends before its samples", end);
            }
        }
    }
}
