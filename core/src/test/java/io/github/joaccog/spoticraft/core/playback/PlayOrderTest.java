package io.github.joaccog.spoticraft.core.playback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

class PlayOrderTest {
    private static final List<String> LIST = List.of("key", "sweden", "cat", "pigstep");

    @Test
    void startsAtTheChosenTrack() {
        assertThat(PlayOrder.of(LIST, "cat").current()).isEqualTo("cat");
    }

    @Test
    void goesThroughTheListAsListed() {
        PlayOrder order = PlayOrder.of(LIST, "sweden");

        assertThat(order.next(Repeat.OFF)).map(PlayOrder::current).contains("cat");
        assertThat(order.previous(Repeat.OFF)).map(PlayOrder::current).contains("key");
    }

    @Test
    void stopsAtEitherEndWithoutRepeat() {
        assertThat(PlayOrder.of(LIST, "pigstep").next(Repeat.OFF)).isEmpty();
        assertThat(PlayOrder.of(LIST, "key").previous(Repeat.OFF)).isEmpty();
    }

    @Test
    void goesRoundWhenRepeatingTheList() {
        assertThat(PlayOrder.of(LIST, "pigstep").next(Repeat.ALL))
                .map(PlayOrder::current)
                .contains("key");
        assertThat(PlayOrder.of(LIST, "key").previous(Repeat.ALL))
                .map(PlayOrder::current)
                .contains("pigstep");
    }

    @Test
    void goesRoundWhenRepeatingOneTrackSoSkippingStillMovesOn() {
        assertThat(PlayOrder.of(LIST, "pigstep").next(Repeat.ONE))
                .map(PlayOrder::current)
                .contains("key");
    }

    @Test
    void refusesATrackOutsideTheList() {
        assertThatThrownBy(() -> PlayOrder.of(LIST, "ward"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The list does not have ward");
    }

    @Test
    void cyclesTheRepeatModesInTheButtonsOrder() {
        assertThat(Repeat.OFF.next()).isEqualTo(Repeat.ALL);
        assertThat(Repeat.ALL.next()).isEqualTo(Repeat.ONE);
        assertThat(Repeat.ONE.next()).isEqualTo(Repeat.OFF);
    }
}
