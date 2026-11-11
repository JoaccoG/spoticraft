package io.github.joaccog.spoticraft.common.ui;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ReorderTest {
    private static final int ROW = 10;

    @Test
    void movesAnItemDownPastTheMiddleOfTheRowsBelow() {
        assertThat(Reorder.to(3, 0, ROW, 16)).isEqualTo(1);
        assertThat(Reorder.to(3, 0, ROW, 30)).isEqualTo(2);
    }

    @Test
    void movesAnItemUpAboveTheMiddleOfTheRowsAbove() {
        assertThat(Reorder.to(3, 2, ROW, 0)).isEqualTo(0);
        assertThat(Reorder.to(3, 2, ROW, 14)).isEqualTo(1);
    }

    @Test
    void leavesAnItemDroppedWhereItIs() {
        assertThat(Reorder.to(3, 1, ROW, 12)).isEqualTo(-1);
        assertThat(Reorder.to(1, 0, ROW, 50)).isEqualTo(-1);
    }
}
