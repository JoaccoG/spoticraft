package io.github.joaccog.spoticraft.infra.tags;

import java.io.BufferedInputStream;
import java.io.IOException;

/**
 * Reads the tags of a FLAC file from its metadata blocks: the Vorbis comments and the pictures. It also reads an ID3v2
 * tag that some taggers put before the FLAC header.
 */
final class FlacTags {
    private static final int VORBIS_COMMENT = 4;
    private static final int PICTURE = 6;

    private FlacTags() {}

    static void read(BufferedInputStream in, FileTags tags) throws IOException {
        in.mark(Id3Tags.HEADER);
        byte[] start = in.readNBytes(Id3Tags.HEADER);
        if (Id3Tags.starts(start)) {
            Id3Tags.read(start, in, tags);
        } else {
            in.reset();
        }
        byte[] magic = in.readNBytes(4);
        if (magic.length < 4 || magic[0] != 'f' || magic[1] != 'L' || magic[2] != 'a' || magic[3] != 'C') {
            throw new IOException("Not a FLAC file");
        }
        boolean last = false;
        while (!last) {
            byte[] header = Bytes.read(in, 4);
            last = (header[0] & 0x80) != 0;
            int type = header[0] & 0x7F;
            int length = Bytes.bigEndian(header, 1, 3);
            switch (type) {
                case VORBIS_COMMENT -> VorbisComments.read(Bytes.read(in, length), 0, tags);
                case PICTURE -> FlacPicture.read(Bytes.read(in, length), tags);
                default -> in.skipNBytes(length);
            }
        }
    }
}
