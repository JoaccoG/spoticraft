package io.github.joaccog.spoticraft.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class WorldExitTest {
    private int stopped;
    private boolean keep;
    private final WorldExit exit = new WorldExit(() -> stopped++, () -> keep);

    @Test
    void stopsTheTrackWhenThePlayerLeavesAWorld() {
        exit.tick(true);
        exit.tick(true);
        exit.tick(false);
        exit.tick(false);

        assertThat(stopped).isEqualTo(1);
    }

    @Test
    void leavesTheTrackPlayingWhenTheSettingsKeepIt() {
        keep = true;

        exit.tick(true);
        exit.tick(false);

        assertThat(stopped).isZero();
    }

    @Test
    void doesNothingInTheTitleScreenBeforeAnyWorld() {
        exit.tick(false);

        assertThat(stopped).isZero();
    }
}
