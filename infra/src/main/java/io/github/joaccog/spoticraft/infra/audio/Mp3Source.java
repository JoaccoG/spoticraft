package io.github.joaccog.spoticraft.infra.audio;

import io.github.joaccog.spoticraft.core.playback.AudioFormat;
import io.github.joaccog.spoticraft.core.playback.PcmSource;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.OptionalLong;
import java.util.stream.IntStream;
import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.BitstreamException;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.DecoderException;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;
import org.jspecify.annotations.Nullable;

/**
 * Decodes one MP3 file with JLayer, a frame at a time as samples are read. The whole file stays in memory, a few
 * megabytes for a track, so one pass over its frame headers tells its length before any decoding.
 *
 * <p>MP3 frames carry no index, so skipping reads the headers of the frames in between. A frame can keep part of its
 * data in the frames before it, and its samples overlap with the frame before it. So a skip starts decoding far enough
 * before the target for the decoder to have both, and drops what it decodes on the way.
 */
final class Mp3Source implements PcmSource {
    /** The most bytes of earlier frames a frame can keep its data in, with room to spare. */
    private static final int RESERVOIR_BYTES = 1024;
    /** Frames decoded right before the target of a skip, so the overlap of their samples is right. */
    private static final int OVERLAP_FRAMES = 2;

    /** The size in bytes of each frame of the file. */
    private final int[] frameSizes;

    private final AudioFormat format;
    private final int frameLength;
    private final long lengthFrames;
    private Bitstream stream;
    private Decoder decoder = new Decoder();
    /** MP3 frames taken from the stream so far. */
    private int framesTaken;

    private short[] pending = new short[0];
    private int pendingAt;
    private int pendingEnd;

    /** Where the next read starts, in samples per channel from the start of the file. */
    private long position;

    Mp3Source(byte[] file) throws IOException {
        Bitstream scan = new Bitstream(new ByteArrayInputStream(file));
        Header first = nextHeader(scan);
        if (first == null) {
            throw new IOException("Not an MP3 file");
        }
        format = new AudioFormat(first.frequency(), first.mode() == Header.SINGLE_CHANNEL ? 1 : 2);
        frameLength = frameLength(first);
        IntStream.Builder sizes = IntStream.builder();
        for (Header header = first; header != null; header = nextHeader(scan)) {
            sizes.add(header.framesize);
            scan.closeFrame();
        }
        frameSizes = sizes.build().toArray();
        lengthFrames = (long) frameSizes.length * frameLength;
        stream = new Bitstream(new ByteArrayInputStream(file));
    }

    @Override
    public AudioFormat format() {
        return format;
    }

    @Override
    public OptionalLong length() {
        return OptionalLong.of(lengthFrames);
    }

    @Override
    public int read(float[] samples, int offset, int length) throws IOException {
        int channels = format.channels();
        int frames = length / channels;
        int written = 0;
        while (written < frames) {
            if (pendingAt == pendingEnd) {
                if (!decodeNext()) {
                    break;
                }
                continue;
            }
            int count = Math.min((pendingEnd - pendingAt) / channels, frames - written);
            int from = offset + written * channels;
            for (int sample = 0; sample < count * channels; sample++) {
                samples[from + sample] = pending[pendingAt + sample] / 32768f;
            }
            pendingAt += count * channels;
            written += count;
            position += count;
        }
        return written == 0 ? -1 : written * channels;
    }

    @Override
    public void skip(long frames) throws IOException {
        long target = Math.min(position + Math.max(frames, 0), lengthFrames);
        int targetFrame = (int) (target / frameLength);
        int firstDecoded = Math.max(targetFrame - OVERLAP_FRAMES, 0);
        for (int reservoir = 0; firstDecoded > 0 && reservoir < RESERVOIR_BYTES; ) {
            firstDecoded--;
            reservoir += frameSizes[firstDecoded];
        }
        if (firstDecoded > framesTaken) {
            while (framesTaken < firstDecoded && nextHeader(stream) != null) {
                stream.closeFrame();
                framesTaken++;
            }
            pendingAt = pendingEnd;
            position = (long) framesTaken * frameLength;
        }
        PcmSource.super.skip(target - position);
    }

    @Override
    public void close() throws IOException {
        try {
            stream.close();
        } catch (BitstreamException problem) {
            throw new IOException(problem);
        }
    }

    /**
     * Decodes the next frame into the pending samples. False at the end of the file. Every frame gives a whole frame of
     * samples: one whose data lies in frames the decoder never saw, or a damaged one, plays as silence so the rest of
     * the track keeps its place.
     */
    private boolean decodeNext() throws IOException {
        Header header = nextHeader(stream);
        if (header == null) {
            return false;
        }
        int size = frameLength * format.channels();
        if (pending.length < size) {
            pending = new short[size];
        }
        int decoded = 0;
        try {
            SampleBuffer output = (SampleBuffer) decoder.decodeFrame(header, stream);
            decoded = Math.min(output.getBufferLength(), size);
            System.arraycopy(output.getBuffer(), 0, pending, 0, decoded);
        } catch (DecoderException | RuntimeException broken) {
            decoder = new Decoder();
        }
        Arrays.fill(pending, decoded, size, (short) 0);
        pendingAt = 0;
        pendingEnd = size;
        stream.closeFrame();
        framesTaken++;
        return true;
    }

    /** The header of the next frame, or null at the end of the file. */
    private static @Nullable Header nextHeader(Bitstream stream) throws IOException {
        try {
            return stream.readFrame();
        } catch (BitstreamException end) {
            return null;
        }
    }

    /** How many samples per channel one frame holds. */
    private static int frameLength(Header header) {
        return switch (header.layer()) {
            case 1 -> 384;
            case 2 -> 1152;
            default -> header.version() == Header.MPEG1 ? 1152 : 576;
        };
    }
}
