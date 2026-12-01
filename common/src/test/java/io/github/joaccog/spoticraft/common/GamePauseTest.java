package io.github.joaccog.spoticraft.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class GamePauseTest {
    private boolean playing = true;
    private boolean wanted = true;
    private int resumed;
    private final GamePause pause = new GamePause(this::pause, () -> resumed++, () -> wanted);

    @Test
    void pausesTheTrackWhileThePauseMenuIsOpen() {
        pause.tick(true);
        pause.tick(true);

        assertThat(playing).isFalse();
        assertThat(resumed).isZero();

        pause.tick(false);

        assertThat(resumed).isEqualTo(1);
    }

    @Test
    void leavesATrackThePlayerPausedThemselfAsItIs() {
        playing = false;

        pause.tick(true);
        pause.tick(false);

        assertThat(resumed).isZero();
    }

    @Test
    void letsTheTrackPlayWhenTheSettingsSaySo() {
        wanted = false;

        pause.tick(true);

        assertThat(playing).isTrue();
    }

    @Test
    void playsTheTrackAgainWhenTheSettingIsTurnedOffMeanwhile() {
        pause.tick(true);

        wanted = false;
        pause.tick(true);

        assertThat(resumed).isEqualTo(1);
    }

    private boolean pause() {
        boolean was = playing;
        playing = false;
        return was;
    }
}
