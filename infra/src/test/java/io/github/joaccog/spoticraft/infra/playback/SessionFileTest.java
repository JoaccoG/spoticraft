package io.github.joaccog.spoticraft.infra.playback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.joaccog.spoticraft.core.playback.PlayOrder;
import io.github.joaccog.spoticraft.core.playback.Session;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SessionFileTest {
    private static final String SWEDEN = "minecraft:music/game/sweden";
    private static final String CAT = "minecraft:records/cat";
    private static final String KEY = "minecraft:music/game/key";

    @TempDir
    Path library;

    @Test
    void keepsNothingBeforeTheFirstSave() throws IOException {
        assertThat(new SessionFile(() -> library).load()).isEmpty();
    }

    @Test
    void keepsWhereTheListenerLeftOff() throws IOException {
        Session left = new Session(
                CAT,
                Duration.ofMillis(61_250),
                new PlayOrder(List.of(KEY, SWEDEN, CAT), List.of(2, 0, 1), 0),
                List.of(SWEDEN),
                false);

        new SessionFile(() -> library).save(Optional.of(left));

        assertThat(new SessionFile(() -> library).load()).contains(left);
    }

    @Test
    void keepsATrackPlayedOutsideAnyList() throws IOException {
        Session left = new Session(SWEDEN, Duration.ZERO, null, List.of(), true);

        new SessionFile(() -> library).save(Optional.of(left));

        assertThat(new SessionFile(() -> library).load()).contains(left);
    }

    @Test
    void forgetsTheSessionWhenNothingIsLeft() throws IOException {
        SessionFile file = new SessionFile(() -> library);
        file.save(Optional.of(new Session(SWEDEN, Duration.ZERO, null, List.of(), false)));

        file.save(Optional.empty());

        assertThat(library.resolve("session.json")).doesNotExist();
        assertThat(file.load()).isEmpty();
    }

    @Test
    void rejectsAFileThatIsNotASession() throws IOException {
        Files.writeString(library.resolve("session.json"), "{\"schemaVersion\": 1, \"queued\": 3}");

        assertThatThrownBy(() -> new SessionFile(() -> library).load()).isInstanceOf(IOException.class);
    }
}
