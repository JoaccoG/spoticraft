package io.github.joaccog.spoticraft.infra.audio;

import com.jcraft.jogg.Packet;
import com.jcraft.jogg.Page;
import com.jcraft.jogg.StreamState;
import com.jcraft.jogg.SyncState;
import com.jcraft.jorbis.Block;
import com.jcraft.jorbis.Comment;
import com.jcraft.jorbis.DspState;
import com.jcraft.jorbis.Info;
import io.github.joaccog.spoticraft.core.playback.AudioFormat;
import io.github.joaccog.spoticraft.core.playback.PcmSource;
import java.io.IOException;
import java.util.OptionalLong;

/**
 * Decodes one Ogg Vorbis stream with JOrbis, a page at a time as samples are read. It plays the first logical stream
 * of the file and stops at its end, trimmed to the exact length its last page records. The whole file stays in
 * memory, a few megabytes for a track, so its length is known from the start.
 */
final class OggVorbisSource implements PcmSource {
    private static final int READ_SIZE = 4096;
    private static final int HEADER_PACKETS = 3;

    private final byte[] file;
    private final OggPages pages;
    private final SyncState sync = new SyncState();
    private final StreamState stream = new StreamState();
    private final Page page = new Page();
    private final Packet packet = new Packet();
    private final Info info = new Info();
    private final Comment comment = new Comment();
    private final DspState dsp = new DspState();
    private final Block block = new Block(dsp);
    private final float[][][] pcm = new float[1][][];
    private final int[] index;
    private final AudioFormat format;

    /** The exact length of the track in frames, from its last page. */
    private long lengthFrames;

    /** Where the next bytes for the sync state start in the file. */
    private int cursor;

    private long decodedFrames;
    private boolean lastPageRead;

    OggVorbisSource(byte[] file) throws IOException {
        this.file = file;
        this.pages = OggPages.of(file);
        this.lengthFrames = pages.length().orElse(Long.MAX_VALUE);
        sync.init();
        info.init();
        comment.init();
        if (!nextPage()) {
            throw new IOException("Not an Ogg stream");
        }
        stream.init(page.serialno());
        takePage();
        for (int header = 0; header < HEADER_PACKETS; header++) {
            if (!nextPacket()) {
                throw new IOException("The Vorbis headers end early");
            }
            if (info.synthesis_headerin(comment, packet) < 0) {
                throw new IOException("Not a Vorbis stream");
            }
        }
        dsp.synthesis_init(info);
        block.init(dsp);
        index = new int[info.channels];
        format = new AudioFormat(info.rate, info.channels);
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
        int frames = length / channels;
        int written = 0;
        while (written < frames && decodedFrames < lengthFrames) {
            int available = dsp.synthesis_pcmout(pcm, index);
            if (available > 0) {
                int count = (int) Math.min(Math.min(available, frames - written), lengthFrames - decodedFrames);
                float[][] channelSamples = pcm[0];
                for (int frame = 0; frame < count; frame++) {
                    int target = offset + (written + frame) * channels;
                    for (int channel = 0; channel < channels; channel++) {
                        samples[target + channel] = channelSamples[channel][index[channel] + frame];
                    }
                }
                dsp.synthesis_read(count);
                decodedFrames += count;
                written += count;
            } else if (nextPacket()) {
                if (block.synthesis(packet) == 0) {
                    dsp.synthesis_blockin(block);
                }
            } else {
                break;
            }
        }
        return written == 0 ? -1 : written * channels;
    }

    /**
     * Jumps to the last page that ends before the target, when that is ahead of where decoding is, and decodes the
     * rest of the way. The decoder starts over at that page: its first packets only prime it, and the first packet
     * that carries a position tells where the samples after it stand.
     */
    @Override
    public void skip(long frames) throws IOException {
        long target = Math.min(decodedFrames + Math.max(frames, 0), lengthFrames);
        int page = pages.lastEndingBy(target);
        if (page >= 0 && pages.granule(page) > decodedFrames) {
            restartAt(pages.offset(page));
        }
        PcmSource.super.skip(target - decodedFrames);
    }

    @Override
    public void close() {
        block.clear();
        dsp.clear();
        info.clear();
        stream.clear();
        sync.clear();
    }

    private void restartAt(int pageOffset) throws IOException {
        sync.reset();
        stream.reset();
        cursor = pageOffset;
        lastPageRead = false;
        dsp.synthesis_init(info);
        block.init(dsp);
        while (nextPacket()) {
            if (block.synthesis(packet) == 0) {
                dsp.synthesis_blockin(block);
            }
            int primed;
            while ((primed = dsp.synthesis_pcmout(pcm, index)) > 0) {
                dsp.synthesis_read(primed);
            }
            if (packet.granulepos >= 0) {
                decodedFrames = packet.granulepos;
                return;
            }
        }
        decodedFrames = lengthFrames;
    }

    /** Moves to the next packet of the stream, reading pages as needed. False once the stream is over. */
    private boolean nextPacket() throws IOException {
        while (true) {
            int result = stream.packetout(packet);
            if (result == 1) {
                return true;
            }
            // -1 marks a gap in the data: JOrbis skips it and goes on with the next packet.
            if (result == 0 && (lastPageRead || !nextPage())) {
                return false;
            }
            if (result == 0) {
                takePage();
            }
        }
    }

    private void takePage() {
        stream.pagein(page);
        if (page.eos() != 0) {
            lastPageRead = true;
            lengthFrames = page.granulepos();
        }
    }

    /** Finds the next page in the file, skipping bytes that do not belong to one. False at the end of the file. */
    private boolean nextPage() throws IOException {
        while (true) {
            int result = sync.pageout(page);
            if (result == 1) {
                return true;
            }
            if (result == 0) {
                int read = Math.min(READ_SIZE, file.length - cursor);
                if (read <= 0) {
                    return false;
                }
                int start = sync.buffer(read);
                System.arraycopy(file, cursor, sync.data, start, read);
                cursor += read;
                sync.wrote(read);
            }
        }
    }
}
