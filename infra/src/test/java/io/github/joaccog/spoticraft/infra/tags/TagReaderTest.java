package io.github.joaccog.spoticraft.infra.tags;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.joaccog.spoticraft.api.source.TrackTags;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Reads files that ffmpeg tagged for these tests: a fifth of a second of tone titled "Ünïcode Song" by Lena Raine on
 * the album "Nether Nights" from 2021 as track 3, in every format, and two files with an 8 by 8 PNG as their cover.
 */
class TagReaderTest {
    private static final TrackTags TAGGED =
            new TrackTags("Ünïcode Song", List.of("Lena Raine"), "Nether Nights", 2021, 3);

    private final TagReader reader = new TagReader();

    @TempDir
    Path folder;

    @ParameterizedTest
    @CsvSource({"tagged-v24.mp3, mp3", "tagged.flac, flac", "tagged.ogg, ogg"})
    void readsTheTagsOfEveryFormat(String name, String format) throws IOException {
        assertThat(reader.tags(fixture(name), format)).isEqualTo(TAGGED);
    }

    @Test
    void readsAnId3v23TagWhoseTextIsUtf16() throws IOException {
        assertThat(reader.tags(fixture("tagged-v23.mp3"), "mp3"))
                .isEqualTo(new TrackTags("Ünïcode Song", List.of("Lena Raine/Nova"), "Nether Nights", 2021, 3));
    }

    @Test
    void readsTheInfoListOfAWavFile() throws IOException {
        assertThat(reader.tags(fixture("tagged.wav"), "wav"))
                .isEqualTo(new TrackTags("Unicode Song", List.of("Lena Raine"), "Nether Nights", 2021, 3));
    }

    @ParameterizedTest
    @CsvSource({"covered.mp3, mp3", "covered.flac, flac"})
    void readsTheCover(String name, String format) throws IOException {
        Picture cover = reader.cover(fixture(name), format).orElseThrow();

        assertThat(cover.mimeType()).isEqualTo("image/png");
        assertThat(cover.data()).isEqualTo(Files.readAllBytes(fixture("cover.png")));
    }

    @Test
    void findsNoCoverInAFileWithoutPictures() throws IOException {
        assertThat(reader.cover(fixture("tagged.flac"), "flac")).isEmpty();
    }

    @Test
    void findsNoTagsInAFileWithoutThem() throws IOException {
        assertThat(reader.tags(fixture("tone-440-mono.ogg"), "ogg"))
                .isEqualTo(new TrackTags(null, List.of(), null, null, null));
        assertThat(reader.tags(fixture("tone-440-880.wav"), "wav")).isEqualTo(TrackTags.NONE);
    }

    @Test
    void readsEveryArtistOfAnId3v24Tag() throws IOException {
        Path file = id3v24(frame("TPE1", text("Lena Raine\u0000Nova")), frame("TIT2", text("Duet")));

        assertThat(reader.tags(file, "mp3").artists()).containsExactly("Lena Raine", "Nova");
    }

    @Test
    void readsTheFrontCoverBeforeAnyOtherPicture() throws IOException {
        Path file = id3v24(
                frame("APIC", picture(0, "image/jpeg", new byte[] {1})),
                frame("APIC", picture(3, "image/png", new byte[] {2})),
                frame("APIC", picture(4, "image/png", new byte[] {3})));

        Picture cover = reader.cover(file, "mp3").orElseThrow();

        assertThat(cover.data()).containsExactly(2);
    }

    @Test
    void rejectsAFileThatIsNotOfItsFormat() throws IOException {
        Path noise = Files.write(folder.resolve("noise.flac"), new byte[64]);

        assertThatThrownBy(() -> reader.tags(noise, "flac"))
                .isInstanceOf(IOException.class)
                .hasMessage("Not a FLAC file");
    }

    @Test
    void refusesATagThatClaimsMoreBytesThanItMayHave() throws IOException {
        Path file =
                Files.write(folder.resolve("huge.mp3"), new byte[] {'I', 'D', '3', 4, 0, 0, 0x7F, 0x7F, 0x7F, 0x7F});

        assertThatThrownBy(() -> reader.tags(file, "mp3")).isInstanceOf(IOException.class);
    }

    private static Path fixture(String name) {
        try {
            return Path.of(Objects.requireNonNull(TagReaderTest.class.getResource("/audio/" + name), name)
                    .toURI());
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    private Path id3v24(byte[]... frames) throws IOException {
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        for (byte[] frame : frames) {
            body.write(frame);
        }
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        file.write(new byte[] {'I', 'D', '3', 4, 0, 0});
        file.write(syncsafe(body.size()));
        body.writeTo(file);
        try (InputStream audio = Files.newInputStream(fixture("tone-440-mono.mp3"))) {
            audio.transferTo(file);
        }
        return Files.write(folder.resolve("made.mp3"), file.toByteArray());
    }

    private static byte[] frame(String id, byte[] data) {
        ByteArrayOutputStream frame = new ByteArrayOutputStream();
        frame.writeBytes(id.getBytes(StandardCharsets.US_ASCII));
        frame.writeBytes(syncsafe(data.length));
        frame.writeBytes(new byte[2]);
        frame.writeBytes(data);
        return frame.toByteArray();
    }

    /** A UTF-8 text frame's data. */
    private static byte[] text(String value) {
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        data.write(3);
        data.writeBytes(value.getBytes(StandardCharsets.UTF_8));
        return data.toByteArray();
    }

    private static byte[] picture(int type, String mimeType, byte[] bytes) {
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        data.write(0);
        data.writeBytes(mimeType.getBytes(StandardCharsets.ISO_8859_1));
        data.write(0);
        data.write(type);
        data.write(0);
        data.writeBytes(bytes);
        return data.toByteArray();
    }

    private static byte[] syncsafe(int size) {
        return new byte[] {
            (byte) ((size >> 21) & 0x7F),
            (byte) ((size >> 14) & 0x7F),
            (byte) ((size >> 7) & 0x7F),
            (byte) (size & 0x7F)
        };
    }
}
