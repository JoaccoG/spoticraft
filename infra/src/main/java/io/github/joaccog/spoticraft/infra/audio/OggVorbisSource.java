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
import java.io.InputStream;

/**
 * Decodes one Ogg Vorbis stream with JOrbis, a page at a time as samples are read. It plays the first logical stream
 * of the file and stops at its end, trimmed to the exact length its last page records.
 */
final class OggVorbisSource implements PcmSource {
    private static final int READ_SIZE = 4096;
    private static final int HEADER_PACKETS = 3;

    private final InputStream input;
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

    /** The exact length of the track in frames, known once its last page is read. */
    private long lengthFrames = Long.MAX_VALUE;

    private long decodedFrames;
    private boolean lastPageRead;

    OggVorbisSource(InputStream input) throws IOException {
        this.input = input;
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

    @Override
    public void close() throws IOException {
        try {
            input.close();
        } finally {
            block.clear();
            dsp.clear();
            info.clear();
            stream.clear();
            sync.clear();
        }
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
                int start = sync.buffer(READ_SIZE);
                int read = input.read(sync.data, start, READ_SIZE);
                if (read <= 0) {
                    return false;
                }
                sync.wrote(read);
            }
        }
    }
}
