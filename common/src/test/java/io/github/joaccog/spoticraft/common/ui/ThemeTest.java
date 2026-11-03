package io.github.joaccog.spoticraft.common.ui;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ThemeTest {
    @Test
    void givesEachMoodItsColour() {
        assertThat(Theme.mood("calm")).isEqualTo(0xFF7FD99A);
        assertThat(Theme.mood("eerie")).isEqualTo(0xFFC7A8FF);
        assertThat(Theme.mood("energetic")).isEqualTo(0xFFF5B766);
        assertThat(Theme.mood("melancholic")).isEqualTo(0xFF86B6F7);
        assertThat(Theme.mood("hopeful")).isEqualTo(Theme.TEXT_MUTED);
    }

    @Test
    void replacesOnlyTheAlpha() {
        assertThat(Theme.withAlpha(0xFF7FD99A, 0x1A)).isEqualTo(0x1A7FD99A);
        assertThat(Theme.withAlpha(0x337FD99A, 0xFF)).isEqualTo(0xFF7FD99A);
    }
}
