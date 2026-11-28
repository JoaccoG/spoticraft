package io.github.joaccog.spoticraft.common.ui;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class CoverPixelsTest {
    private static final int RED = 0xFFFF0000;
    private static final int BLUE = 0xFF0000FF;

    @Test
    void averagesEachBlockIntoOnePixel() {
        int[] picture = {
            RED, RED, BLUE, BLUE,
            RED, RED, BLUE, BLUE,
            BLUE, BLUE, RED, BLUE,
            BLUE, BLUE, BLUE, BLUE
        };

        int[] square = CoverPixels.fit(picture, 4, 4, 2);

        assertThat(square).containsExactly(RED, BLUE, BLUE, 0xFF3F00BF);
    }

    @Test
    void keepsTheMiddleSquareOfAWidePicture() {
        int[] picture = {
            RED, BLUE, BLUE, RED,
            RED, BLUE, BLUE, RED
        };

        assertThat(CoverPixels.fit(picture, 4, 2, 1)).containsExactly(BLUE);
    }

    @Test
    void stretchesASmallPicture() {
        int[] picture = {RED};

        int[] square = CoverPixels.fit(picture, 1, 1, 3);

        int[] red = new int[9];
        Arrays.fill(red, RED);
        assertThat(square).containsExactly(red);
    }

    @Test
    void keepsTheTransparencyOfThePicture() {
        int[] picture = {0x00FFFFFF, 0xFFFFFFFF};

        assertThat(CoverPixels.fit(picture, 2, 1, 1)).containsExactly(0x00FFFFFF);
    }
}
