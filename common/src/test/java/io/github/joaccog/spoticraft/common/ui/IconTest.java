package io.github.joaccog.spoticraft.common.ui;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class IconTest {
    @ParameterizedTest
    @EnumSource(Icon.class)
    void isARectangleOfPixels(Icon icon) {
        assertThat(icon.rows())
                .allSatisfy(row -> assertThat(row).hasSize(icon.width()).matches("[#.]+"));
        assertThat(icon.rows()).anySatisfy(row -> assertThat(row).contains("#"));
    }

    @Test
    void fitsTheControlsOfThePlayer() {
        for (Icon icon : Icon.values()) {
            assertThat(icon.width()).as(icon.name()).isBetween(4, 9);
            assertThat(icon.height()).as(icon.name()).isBetween(4, 9);
        }
    }
}
