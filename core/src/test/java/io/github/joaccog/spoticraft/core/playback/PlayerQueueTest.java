package io.github.joaccog.spoticraft.core.playback;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PlayerQueueTest {
    private static final String KEY = "minecraft:music/game/key";
    private static final String SWEDEN = "minecraft:music/game/sweden";
    private static final String CAT = "minecraft:records/cat";
    private static final String WARD = "minecraft:records/ward";
    private static final String LONG = "othermod:music/unknown";
    private static final List<String> LIST = List.of(KEY, SWEDEN, CAT);

    private final PlayerRig rig = new PlayerRig(KEY, SWEDEN, CAT, WARD, LONG);
    private final SavedModes saved = new SavedModes();
    /** The tracks the listener never wants to hear. */
    private final Set<String> blocked = new HashSet<>();

    private final PlayerQueue queue =
            new PlayerQueue(rig.player, rig.events, rig.clock, saved, id -> !blocked.contains(id), new Random(3));

    @BeforeEach
    void start() {
        queue.start();
    }

    @Test
    void tellsWhereTheListenerIs() {
        queue.play(LIST, SWEDEN);
        queue.add(WARD);
        rig.worker.runAll();
        rig.clock.advance(Duration.ofMillis(2));

        Session session = queue.session().orElseThrow();

        assertThat(session.trackId()).isEqualTo(SWEDEN);
        assertThat(session.position()).isEqualTo(Duration.ofMillis(2));
        assertThat(session.order()).isEqualTo(PlayOrder.of(LIST, SWEDEN));
        assertThat(session.queued()).containsExactly(WARD);
        assertThat(session.fromQueue()).isFalse();
    }

    @Test
    void tellsNothingWithoutATrack() {
        assertThat(queue.session()).isEmpty();
    }

    @Test
    void takesBackWhereTheListenerLeftOffWithTheTrackWaiting() {
        Session left = new Session(SWEDEN, Duration.ofMillis(2), PlayOrder.of(LIST, SWEDEN), List.of(WARD), false);

        assertThat(queue.restore(left)).isTrue();

        assertThat(rig.player.progress().orElseThrow().paused()).isTrue();
        assertThat(rig.output.started).isEmpty();
        assertThat(queue.upNext()).isEqualTo(new UpNext(List.of(WARD), List.of(CAT)));
    }

    @Test
    void goesOnFromATakenBackTrackOnceItEnds() {
        queue.restore(new Session(SWEDEN, Duration.ZERO, PlayOrder.of(LIST, SWEDEN), List.of(), false));
        rig.player.resume();
        rig.worker.runAll();

        rig.output.drain();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(SWEDEN, CAT);
    }

    @Test
    void takesBackNothingForATrackThePlayerNoLongerKnows() {
        Session left = new Session("minecraft:records/gone", Duration.ZERO, null, List.of(WARD), false);

        assertThat(queue.restore(left)).isFalse();
        assertThat(queue.upNext()).isEqualTo(UpNext.EMPTY);
    }

    @Test
    void goesOnToTheNextTrackOfTheListWhenOneEnds() {
        queue.play(LIST, SWEDEN);
        rig.worker.runAll();

        rig.output.drain();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(SWEDEN, CAT);
    }

    @Test
    void playsATrackTheListHasTwiceFromThePlaceChosen() {
        queue.play(List.of(SWEDEN, CAT, SWEDEN, KEY), 2);
        rig.worker.runAll();

        rig.output.drain();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(SWEDEN, KEY);
    }

    @Test
    void playsNothingFromAPlaceTheListDoesNotHave() {
        assertThat(queue.play(LIST, 3)).isFalse();
        assertThat(queue.play(LIST, -1)).isFalse();
    }

    @Test
    void playsAWholeListFromItsFirstTrack() {
        assertThat(queue.playAll(LIST)).isTrue();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(KEY);
        assertThat(queue.upNext().listed()).containsExactly(SWEDEN, CAT);
    }

    @Test
    void playsAWholeListFromAnyTrackWhenShuffling() {
        queue.shuffle(true);

        queue.playAll(LIST);
        rig.worker.runAll();

        assertThat(queue.upNext().listed()).hasSize(2).doesNotContain(rig.output.started.getFirst());
    }

    @Test
    void playsNothingFromAnEmptyList() {
        assertThat(queue.playAll(List.of())).isFalse();
    }

    @Test
    void skipsATrackTheListenerNeverWantsToHear() {
        blocked.add(SWEDEN);
        queue.play(LIST, KEY);
        rig.worker.runAll();

        rig.output.drain();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(KEY, CAT);
    }

    @Test
    void skipsBlockedTracksInTheQueue() {
        blocked.add(CAT);
        queue.add(CAT);
        queue.add(WARD);

        queue.next();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(WARD);
        assertThat(queue.upNext().queued()).isEmpty();
    }

    @Test
    void goesBackPastABlockedTrack() {
        queue.play(LIST, CAT);
        rig.worker.runAll();
        blocked.add(SWEDEN);

        queue.previous();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(CAT, KEY);
    }

    @Test
    void stopsWhenEveryTrackLeftIsBlocked() {
        blocked.add(SWEDEN);
        blocked.add(CAT);
        queue.play(LIST, KEY);
        rig.worker.runAll();

        assertThat(queue.next()).isFalse();
    }

    @Test
    void goesRoundToTheOnlyAllowedTrackWhenRepeatingTheList() {
        blocked.add(SWEDEN);
        blocked.add(CAT);
        queue.repeat(Repeat.ALL);
        queue.play(LIST, KEY);
        rig.worker.runAll();

        rig.output.drain();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(KEY, KEY);
    }

    @Test
    void playsNoBlockedTrackWhenAskedTo() {
        blocked.add(SWEDEN);

        assertThat(queue.play(LIST, SWEDEN)).isFalse();
        assertThat(queue.play(LIST, 1)).isFalse();
        queue.play(LIST, KEY);
        assertThat(queue.jumpAhead(1, SWEDEN)).isFalse();
        queue.add(SWEDEN);
        assertThat(queue.jumpToQueued(0, SWEDEN)).isFalse();
    }

    @Test
    void playsAWholeListFromItsFirstAllowedTrack() {
        blocked.add(KEY);

        queue.playAll(LIST);
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(SWEDEN);
        assertThat(queue.playAll(List.of(KEY))).isFalse();
    }

    @Test
    void stopsAfterTheLastTrackWithoutRepeat() {
        queue.play(LIST, CAT);
        rig.worker.runAll();

        rig.output.drain();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(CAT);
        assertThat(rig.player.playing()).isEmpty();
    }

    @Test
    void startsTheListOverWhenRepeatingIt() {
        queue.repeat(Repeat.ALL);
        queue.play(LIST, CAT);
        rig.worker.runAll();

        rig.output.drain();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(CAT, KEY);
    }

    @Test
    void playsTheSameTrackAgainWhenRepeatingOne() {
        queue.repeat(Repeat.ONE);
        queue.play(LIST, SWEDEN);
        rig.worker.runAll();

        rig.output.drain();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(SWEDEN, SWEDEN);
    }

    @Test
    void leavesATrackStoppedByHandStopped() {
        queue.play(LIST, SWEDEN);
        rig.worker.runAll();

        rig.player.stop();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(SWEDEN);
    }

    @Test
    void skipsToTheNextTrack() {
        queue.play(LIST, SWEDEN);
        rig.worker.runAll();

        assertThat(queue.next()).isTrue();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(SWEDEN, CAT);
        assertThat(queue.next()).as("the last track").isFalse();
    }

    @Test
    void goesBackToTheTrackBeforeInItsFirstSeconds() {
        queue.play(LIST, SWEDEN);
        rig.worker.runAll();
        rig.clock.advance(Duration.ofSeconds(2));

        assertThat(queue.previous()).isTrue();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(SWEDEN, KEY);
    }

    @Test
    void startsTheTrackOverLaterOn() {
        queue.play(List.of(KEY, LONG), LONG);
        rig.worker.runAll();
        rig.clock.advance(Duration.ofSeconds(5));

        assertThat(queue.previous()).isTrue();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(LONG, LONG);
        assertThat(rig.published).endsWith(new PlaybackSeeked(LONG, Duration.ZERO));
    }

    @Test
    void startsTheFirstTrackOverWithoutRepeat() {
        queue.play(LIST, KEY);
        rig.worker.runAll();

        assertThat(queue.previous()).isTrue();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(KEY, KEY);
        assertThat(rig.published).endsWith(new PlaybackSeeked(KEY, Duration.ZERO));
    }

    @Test
    void doesNothingOnPreviousWhenNothingPlays() {
        assertThat(queue.previous()).isFalse();
        assertThat(queue.next()).isFalse();
    }

    @Test
    void playsEveryTrackOnceWhenShuffled() {
        queue.shuffle(true);
        queue.play(LIST, SWEDEN);
        rig.worker.runAll();

        for (int i = 0; i < LIST.size(); i++) {
            rig.output.drain();
            rig.worker.runAll();
        }

        assertThat(rig.output.started).first().isEqualTo(SWEDEN);
        assertThat(rig.output.started).containsExactlyInAnyOrderElementsOf(LIST);
    }

    @Test
    void putsTheListBackInOrderWhenShuffleTurnsOff() {
        queue.shuffle(true);
        queue.play(LIST, KEY);
        rig.worker.runAll();

        queue.shuffle(false);
        queue.next();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(KEY, SWEDEN);
        assertThat(queue.modes().shuffle()).isFalse();
    }

    @Test
    void takesBackTheSavedModes() {
        SavedModes earlier = new SavedModes();
        earlier.modes = new PlayModes(true, Repeat.ONE);
        PlayerQueue later = new PlayerQueue(rig.player, rig.events, rig.clock, earlier, TrackFilter.ALL, new Random(3));

        later.start();

        assertThat(later.modes()).isEqualTo(new PlayModes(true, Repeat.ONE));
    }

    @Test
    void savesTheModesWhenTheyChange() {
        queue.shuffle(true);
        queue.repeat(Repeat.ALL);
        queue.repeat(Repeat.ALL);

        assertThat(saved.saves).containsExactly(new PlayModes(true, Repeat.OFF), new PlayModes(true, Repeat.ALL));
    }

    @Test
    void playsATrackOutsideItsListAlone() {
        queue.play(LIST, WARD);
        rig.worker.runAll();

        rig.output.drain();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(WARD);
    }

    @Test
    void playsQueuedTracksBeforeGoingOnWithTheList() {
        queue.play(LIST, KEY);
        rig.worker.runAll();
        queue.add(WARD);
        queue.add(LONG);

        for (int i = 0; i < 3; i++) {
            rig.output.drain();
            rig.worker.runAll();
        }

        assertThat(rig.output.started).containsExactly(KEY, WARD, LONG, SWEDEN);
    }

    @Test
    void playsATrackAddedNextBeforeTheOthersQueued() {
        queue.play(LIST, KEY);
        rig.worker.runAll();
        queue.add(WARD);
        queue.addNext(CAT);

        assertThat(queue.next()).isTrue();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(KEY, CAT);
    }

    @Test
    void keepsTheQueueWhenAnotherTrackIsChosen() {
        queue.play(LIST, KEY);
        rig.worker.runAll();
        queue.add(WARD);

        queue.play(LIST, CAT);
        rig.worker.runAll();
        rig.output.drain();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(KEY, CAT, WARD);
    }

    @Test
    void playsTheQueueAfterTheLastTrackOfTheList() {
        queue.play(LIST, CAT);
        rig.worker.runAll();
        queue.add(WARD);

        rig.output.drain();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(CAT, WARD);
    }

    @Test
    void playsTheQueueWithNoListChosen() {
        queue.add(WARD);

        assertThat(queue.next()).isTrue();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(WARD);
    }

    @Test
    void repeatsAQueuedTrackWhenRepeatingOne() {
        queue.repeat(Repeat.ONE);
        queue.add(WARD);
        queue.next();
        rig.worker.runAll();

        rig.output.drain();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(WARD, WARD);
    }

    @Test
    void goesBackFromAQueuedTrackToTheListsTrack() {
        queue.play(LIST, SWEDEN);
        rig.worker.runAll();
        queue.add(WARD);
        queue.next();
        rig.worker.runAll();

        assertThat(queue.previous()).isTrue();
        rig.worker.runAll();
        queue.next();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(SWEDEN, WARD, SWEDEN, CAT);
    }

    @Test
    void takesATrackOutOfTheQueue() {
        queue.add(WARD);
        queue.add(CAT);

        assertThat(queue.remove(1, WARD)).as("not where the listener saw it").isFalse();
        assertThat(queue.remove(0, WARD)).isTrue();
        queue.next();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(CAT);
    }

    @Test
    void movesAQueuedTrack() {
        queue.add(WARD);
        queue.add(CAT);
        queue.add(KEY);

        assertThat(queue.move(2, 0, KEY)).isTrue();
        assertThat(queue.move(0, 3, KEY)).as("past the end").isFalse();
        for (int i = 0; i < 3; i++) {
            queue.next();
            rig.worker.runAll();
        }

        assertThat(rig.output.started).containsExactly(KEY, WARD, CAT);
    }

    @Test
    void jumpsToAQueuedTrackDroppingTheOnesBefore() {
        queue.add(WARD);
        queue.add(CAT);
        queue.add(KEY);

        assertThat(queue.jumpToQueued(1, CAT)).isTrue();
        rig.worker.runAll();
        queue.next();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(CAT, KEY);
        assertThat(queue.jumpToQueued(0, WARD)).as("dropped").isFalse();
    }

    @Test
    void jumpsAheadInTheListKeepingTheQueue() {
        queue.play(LIST, KEY);
        rig.worker.runAll();
        queue.add(WARD);

        assertThat(queue.jumpAhead(1, CAT)).as("not that far ahead").isFalse();
        assertThat(queue.jumpAhead(2, CAT)).isTrue();
        rig.worker.runAll();
        queue.next();
        rig.worker.runAll();

        assertThat(rig.output.started).containsExactly(KEY, CAT, WARD);
    }

    @Test
    void tellsWhatPlaysNext() {
        List<UpNext> told = new ArrayList<>();
        rig.events.subscribe(UpNextChanged.class, Runnable::run, changed -> told.add(changed.upNext()));

        queue.play(LIST, KEY);
        queue.add(WARD);
        queue.next();

        assertThat(told)
                .containsExactly(
                        new UpNext(List.of(), List.of(SWEDEN, CAT)),
                        new UpNext(List.of(WARD), List.of(SWEDEN, CAT)),
                        new UpNext(List.of(), List.of(SWEDEN, CAT)));
        assertThat(queue.upNext()).isEqualTo(told.getLast());
    }

    @Test
    void tellsTheListGoesRoundWhenRepeatingIt() {
        queue.play(LIST, SWEDEN);

        queue.repeat(Repeat.ALL);

        assertThat(queue.upNext().listed()).containsExactly(CAT, KEY);
    }

    private static final class SavedModes implements PlayModeStore {
        private final List<PlayModes> saves = new ArrayList<>();
        private PlayModes modes = PlayModes.DEFAULT;

        @Override
        public PlayModes load() {
            return modes;
        }

        @Override
        public void save(PlayModes modes) {
            saves.add(modes);
            this.modes = modes;
        }
    }
}
