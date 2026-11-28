package io.github.joaccog.spoticraft.infra.tags;

import io.github.joaccog.spoticraft.api.source.TrackTags;
import jakarta.inject.Inject;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Reads what a music file says about itself with readers of Spoticraft's own (ADR-0012): ID3v2 for MP3, Vorbis
 * comments for Ogg and FLAC, and the INFO list for WAV. It reads only the start of a file, or for WAV the chunks
 * around the samples.
 */
public final class TagReader {
    @Inject
    public TagReader() {}

    /**
     * The tags of a file.
     *
     * @param format the file's format, named by its extension, such as {@code mp3}
     * @throws IOException when the file cannot be read or is not of its format
     */
    public TrackTags tags(Path file, String format) throws IOException {
        return read(file, format).tags();
    }

    /** The cover of a file: its front cover, or else the first picture it carries. */
    public Optional<Picture> cover(Path file, String format) throws IOException {
        return Optional.ofNullable(read(file, format).cover());
    }

    private static FileTags read(Path file, String format) throws IOException {
        FileTags tags = new FileTags();
        try (InputStream content = Files.newInputStream(file);
                BufferedInputStream in = new BufferedInputStream(content)) {
            switch (format) {
                case "mp3" -> {
                    byte[] header = in.readNBytes(Id3Tags.HEADER);
                    if (Id3Tags.starts(header)) {
                        Id3Tags.read(header, in, tags);
                    }
                }
                case "flac" -> FlacTags.read(in, tags);
                case "ogg" -> OggTags.read(in, tags);
                case "wav" -> WavTags.read(in, tags);
                default -> throw new IOException("Spoticraft reads no tags from " + format + " files");
            }
        }
        return tags;
    }
}
