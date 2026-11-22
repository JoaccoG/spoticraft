package io.github.joaccog.spoticraft.common;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.core.catalog.Place;
import io.github.joaccog.spoticraft.core.context.PlaceAdjustment;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LibraryGameMusicTest {
    @TempDir
    Path library;

    @Test
    void keepsTheChangesInTheLibrary() {
        Map<Place, PlaceAdjustment> adjustments =
                Map.of(Place.Situation.MENU, PlaceAdjustment.NONE.leavingOut("minecraft:music/menu/mutation"));

        store().save(adjustments);

        assertThat(store().load()).isEqualTo(adjustments);
    }

    @Test
    void playsAsInVanillaAndKeepsAFileItCannotRead() throws IOException {
        Path file = library.resolve("game_music.json");
        Files.writeString(file, "not json");

        assertThat(store().load()).isEmpty();
        assertThat(Files.readString(file)).isEqualTo("not json");
    }

    private LibraryGameMusic store() {
        return new LibraryGameMusic(() -> library);
    }
}
