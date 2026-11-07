package io.github.joaccog.spoticraft.common.ui;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PlayerLayoutTest {
    @ParameterizedTest
    @CsvSource({"427, 240", "480, 270", "640, 360", "960, 540", "1920, 1080"})
    void fillsTheScreenWithoutOverlaps(int width, int height) {
        PlayerLayout layout = PlayerLayout.of(width, height);

        assertThat(layout.sidebar().x()).isEqualTo(PlayerLayout.MARGIN);
        assertThat(layout.main().x()).isEqualTo(layout.sidebar().right() + PlayerLayout.GAP);
        assertThat(layout.main().right()).isEqualTo(width - PlayerLayout.MARGIN);
        assertThat(layout.main().height()).isEqualTo(layout.sidebar().height());
        assertThat(layout.bar().y()).isEqualTo(layout.main().bottom() + PlayerLayout.GAP);
        assertThat(layout.bar().bottom()).isEqualTo(height - PlayerLayout.MARGIN);
        assertThat(layout.bar().width()).isEqualTo(width - 2 * PlayerLayout.MARGIN);
    }

    @ParameterizedTest
    @CsvSource({"427, 240", "640, 360", "1920, 1080"})
    void makesRoomForUpNextOnTheRight(int width, int height) {
        PlayerLayout closed = PlayerLayout.of(width, height);
        PlayerLayout open = PlayerLayout.of(width, height, true);

        assertThat(closed.upNext().width()).isZero();
        assertThat(open.upNext().right()).isEqualTo(width - PlayerLayout.MARGIN);
        assertThat(open.upNext().width()).isBetween(PlayerLayout.UP_NEXT_MIN, PlayerLayout.UP_NEXT_MAX);
        assertThat(open.main().right()).isEqualTo(open.upNext().x() - PlayerLayout.GAP);
        assertThat(open.upNext().height()).isEqualTo(open.main().height());
        assertThat(open.bar()).isEqualTo(closed.bar());
    }

    @ParameterizedTest
    @CsvSource({"427, 100", "640, 106", "960, 150"})
    void growsTheSidebarWithTheScreenWithinLimits(int width, int sidebar) {
        assertThat(PlayerLayout.of(width, 360).sidebar().width()).isEqualTo(sidebar);
    }
}
