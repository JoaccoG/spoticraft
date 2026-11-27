package io.github.joaccog.spoticraft.infra.audio;

import io.github.joaccog.spoticraft.core.playback.AudioFormat;
import io.github.joaccog.spoticraft.core.playback.PcmSource;
import io.nayuki.flac.common.FrameInfo;
import io.nayuki.flac.common.SeekTable;
import io.nayuki.flac.common.StreamInfo;
import io.nayuki.flac.decode.FrameDecoder;
import java.io.BufferedInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.util.OptionalLong;
import org.jspecify.annotations.Nullable;

/**
 * Decodes one FLAC file a frame at a time as samples are read, straight from the file. Skipping jumps to the last
 * point of the file's seek table before the target, when it has one, and decodes the rest of the way.
 */
final class FlacSource implements PcmSource {
    private static final int FLAC_MAGIC = 0x664C6143;
    private static final int ID3_HEADER = 10;
    private static final int STREAM_INFO = 0;
    private static final int SEEK_TABLE = 3;
    /** The most samples per channel a FLAC frame holds. */
    private static final int MAX_FRAME = 65536;
    /** The sample offset that marks a placeholder point of a seek table. */
    private static final long PLACEHOLDER = -1;

    private final StreamFlacInput input;
    private final StreamInfo info;
    private final @Nullable SeekTable seekTable;
    /** Where the first frame starts, the base of the seek table's file offsets. */
    private final long framesStart;

    private final FrameDecoder frames;
    private final AudioFormat format;
    private final float scale;
    private final int[][] block;
    private int blockAt;
    private int blockEnd;
    /** Where the next read starts, in samples per channel from the start of the file. */
    private long position;

    private FlacSource(StreamFlacInput input) throws IOException {
        this.input = input;
        if (input.readUint(32) != FLAC_MAGIC) {
            throw new IOException("Not a FLAC file");
        }
        StreamInfo streamInfo = null;
        SeekTable table = null;
        boolean last = false;
        while (!last) {
            last = input.readUint(1) != 0;
            int type = input.readUint(7);
            byte[] data = new byte[input.readUint(24)];
            input.readFully(data);
            if (type == STREAM_INFO) {
                streamInfo = new StreamInfo(data);
            } else if (type == SEEK_TABLE) {
                table = new SeekTable(data);
            }
        }
        if (streamInfo == null) {
            throw new IOException("The FLAC file has no stream info");
        }
        info = streamInfo;
        seekTable = table;
        framesStart = input.getPosition();
        frames = new FrameDecoder(input, info.sampleDepth);
        format = new AudioFormat(info.sampleRate, info.numChannels);
        scale = 1f / (1L << (info.sampleDepth - 1));
        block = new int[info.numChannels][MAX_FRAME];
    }

    /** Reads the header of a FLAC file up to its first frame. The source it returns owns {@code content}. */
    static FlacSource open(InputStream content) throws IOException {
        BufferedInputStream buffered = new BufferedInputStream(content);
        StreamFlacInput input = new StreamFlacInput(buffered);
        try {
            skipId3(buffered);
            return new FlacSource(input);
        } catch (EOFException end) {
            input.close();
            throw new IOException("The FLAC file ends before its first frame", end);
        } catch (IOException | RuntimeException problem) {
            input.close();
            throw problem instanceof IOException io ? io : new IOException("Not a FLAC file", problem);
        }
    }

    @Override
    public AudioFormat format() {
        return format;
    }

    @Override
    public OptionalLong length() {
        return info.numSamples > 0 ? OptionalLong.of(info.numSamples) : OptionalLong.empty();
    }

    @Override
    public int read(float[] samples, int offset, int length) throws IOException {
        int channels = format.channels();
        int frameCount = length / channels;
        int written = 0;
        while (written < frameCount) {
            if (blockAt == blockEnd) {
                if (!decodeNext()) {
                    break;
                }
                continue;
            }
            int count = Math.min(blockEnd - blockAt, frameCount - written);
            for (int frame = 0; frame < count; frame++) {
                int target = offset + (written + frame) * channels;
                for (int channel = 0; channel < channels; channel++) {
                    samples[target + channel] = block[channel][blockAt + frame] * scale;
                }
            }
            blockAt += count;
            written += count;
            position += count;
        }
        return written == 0 ? -1 : written * channels;
    }

    @Override
    public void skip(long frameCount) throws IOException {
        long target = position + Math.max(frameCount, 0);
        if (info.numSamples > 0) {
            target = Math.min(target, info.numSamples);
        }
        if (target - position > blockEnd - blockAt) {
            jumpBefore(target);
        }
        while (target - position > blockEnd - blockAt) {
            position += blockEnd - blockAt;
            blockAt = blockEnd;
            if (!decodeNext()) {
                return;
            }
        }
        blockAt += (int) (target - position);
        position = target;
    }

    @Override
    public void close() throws IOException {
        input.close();
    }

    /** Moves to the last seek point before {@code target} that lies ahead, if the file has one. */
    private void jumpBefore(long target) throws IOException {
        if (seekTable == null) {
            return;
        }
        SeekTable.SeekPoint best = null;
        for (SeekTable.SeekPoint point : seekTable.points) {
            if (point.sampleOffset == PLACEHOLDER || point.sampleOffset > target) {
                break;
            }
            if (point.sampleOffset > position && framesStart + point.fileOffset >= input.taken()) {
                best = point;
            }
        }
        if (best != null) {
            input.seekTo(framesStart + best.fileOffset);
            position = best.sampleOffset;
            blockAt = 0;
            blockEnd = 0;
        }
    }

    /** Decodes the next frame into the block. False at the end of the file. */
    private boolean decodeNext() throws IOException {
        FrameInfo frame;
        try {
            frame = frames.readFrame(block, 0);
        } catch (EOFException end) {
            frame = null;
        } catch (RuntimeException broken) {
            throw new IOException("The FLAC file has a damaged frame", broken);
        }
        if (frame == null) {
            blockAt = 0;
            blockEnd = 0;
            return false;
        }
        blockAt = 0;
        blockEnd = frame.blockSize;
        return true;
    }

    /** Skips an ID3v2 tag that some taggers put before the FLAC header. */
    private static void skipId3(BufferedInputStream content) throws IOException {
        // The tag starts with "ID3", two bytes of version and one of flags, then its size in four bytes of seven bits.
        content.mark(ID3_HEADER);
        byte[] header = content.readNBytes(ID3_HEADER);
        if (header.length < ID3_HEADER || header[0] != 'I' || header[1] != 'D' || header[2] != '3') {
            content.reset();
            return;
        }
        int size = 0;
        for (int i = 6; i < ID3_HEADER; i++) {
            size = (size << 7) | (header[i] & 0x7F);
        }
        content.skipNBytes(size);
    }
}
