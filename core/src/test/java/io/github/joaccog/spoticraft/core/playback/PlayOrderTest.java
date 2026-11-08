package io.github.joaccog.spoticraft.core.playback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;

class PlayOrderTest {
    private static final List<String> LIST = List.of("key", "sweden", "cat", "pigstep");

    @Test
    void startsAtTheChosenTrack() {
        assertThat(PlayOrder.of(LIST, "cat").current()).isEqualTo("cat");
    }

    @Test
    void startsAtTheTrackInTheChosenPlace() {
        PlayOrder order = PlayOrder.of(List.of("key", "cat", "key", "pigstep"), 2);

        assertThat(order.current()).isEqualTo("key");
        assertThat(order.next(Repeat.OFF)).map(PlayOrder::current).contains("pigstep");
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
    void listsTheTracksStillToCome() {
        assertThat(PlayOrder.of(LIST, "sweden").upcoming(Repeat.OFF)).containsExactly("cat", "pigstep");
        assertThat(PlayOrder.of(LIST, "pigstep").upcoming(Repeat.OFF)).isEmpty();
    }

    @Test
    void listsTheTracksBeforeAfterTheLastWhenGoingRound() {
        assertThat(PlayOrder.of(LIST, "cat").upcoming(Repeat.ALL)).containsExactly("pigstep", "key", "sweden");
    }

    @Test
    void jumpsToATrackStillToCome() {
        PlayOrder order = PlayOrder.of(LIST, "key");

        assertThat(order.ahead(2, Repeat.OFF)).map(PlayOrder::current).contains("cat");
        assertThat(order.ahead(4, Repeat.OFF)).as("past the last").isEmpty();
        assertThat(order.ahead(0, Repeat.OFF)).as("the current track").isEmpty();
    }

    @Test
    void jumpsRoundWhenRepeatingTheList() {
        assertThat(PlayOrder.of(LIST, "cat").ahead(2, Repeat.ALL))
                .map(PlayOrder::current)
                .contains("key");
    }

    @Test
    void shufflesTheRestOfTheListAfterTheCurrentTrack() {
        PlayOrder shuffled = PlayOrder.of(LIST, "cat").shuffled(new Random(7));

        List<String> played = playedFrom(shuffled);

        assertThat(played.getFirst()).isEqualTo("cat");
        assertThat(played).containsExactlyInAnyOrderElementsOf(LIST);
        assertThat(shuffled.next(Repeat.OFF)).isPresent();
    }

    @Test
    void shufflesDifferentlyEachTime() {
        List<String> many = new ArrayList<>();
        for (int i = 0; i < 50; i++) {
            many.add("track-" + i);
        }
        Random random = new Random(11);

        PlayOrder first = PlayOrder.of(many, "track-0").shuffled(random);
        PlayOrder second = PlayOrder.of(many, "track-0").shuffled(random);

        assertThat(playedFrom(first)).isNotEqualTo(playedFrom(second));
    }

    @Test
    void goesBackToTheListedOrderAtTheSameTrack() {
        PlayOrder shuffled = PlayOrder.of(LIST, "cat").shuffled(new Random(7));
        PlayOrder later = shuffled.next(Repeat.OFF).orElseThrow();

        PlayOrder listed = later.unshuffled();

        assertThat(listed.current()).isEqualTo(later.current());
        assertThat(playedFrom(PlayOrder.of(LIST, "key").unshuffled())).isEqualTo(LIST);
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

    /** The tracks from the current one to the end of the order. */
    private static List<String> playedFrom(PlayOrder start) {
        List<String> played = new ArrayList<>();
        Optional<PlayOrder> order = Optional.of(start);
        while (order.isPresent()) {
            played.add(order.get().current());
            order = order.get().next(Repeat.OFF);
        }
        return played;
    }
}
