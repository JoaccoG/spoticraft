package io.github.joaccog.spoticraft.infra.tags;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Reads the Vorbis comments of an Ogg Vorbis file. They are the second packet of the file's first stream, right after
 * the packet that describes the audio, so it reads only the first pages.
 */
final class OggTags {
    private static final int PAGE_HEADER = 27;
    private static final int COMMENT_PACKET = 1;
    /** The packet type and the word {@code vorbis} that start the comment packet. */
    private static final int COMMENT_PREFIX = 7;

    private OggTags() {}

    static void read(InputStream in, FileTags tags) throws IOException {
        ByteArrayOutputStream packet = new ByteArrayOutputStream();
        int packets = 0;
        long serial = -1;
        long total = 0;
        while (true) {
            byte[] header = in.readNBytes(PAGE_HEADER);
            if (header.length < PAGE_HEADER) {
                return;
            }
            if (header[0] != 'O' || header[1] != 'g' || header[2] != 'g' || header[3] != 'S') {
                throw new IOException("Not an Ogg file");
            }
            long pageSerial = Bytes.littleEndian(header, 14, 4);
            byte[] lacing = Bytes.read(in, header[26] & 0xFF);
            int bodyLength = 0;
            for (byte value : lacing) {
                bodyLength += value & 0xFF;
            }
            byte[] body = Bytes.read(in, bodyLength);
            if (serial == -1) {
                serial = pageSerial;
            } else if (pageSerial != serial) {
                continue;
            }
            total += bodyLength;
            if (total > Bytes.MAX_TAG) {
                throw new IOException("The Ogg file has more header than any tag needs");
            }
            int at = 0;
            for (byte value : lacing) {
                int size = value & 0xFF;
                packet.write(body, at, size);
                at += size;
                if (size < 255) {
                    if (packets == COMMENT_PACKET) {
                        byte[] comments = packet.toByteArray();
                        if (comments.length > COMMENT_PREFIX && comments[0] == 3) {
                            VorbisComments.read(comments, COMMENT_PREFIX, tags);
                        }
                        return;
                    }
                    packets++;
                    packet.reset();
                }
            }
        }
    }
}
