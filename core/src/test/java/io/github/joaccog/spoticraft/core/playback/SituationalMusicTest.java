package io.github.joaccog.spoticraft.core.playback;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.core.catalog.Place;
import io.github.joaccog.spoticraft.core.catalog.Track;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SituationalMusicTest {
    private static final String CLARK = "minecraft:music/game/clark";
    private static final String SWEDEN = "minecraft:music/game/sweden";
    private static final String CAT = "minecraft:records/cat";
    private static final MusicSituation SURVIVAL = new MusicSituation(Place.Situation.SURVIVAL, 10, 20, false);
    private static final MusicSituation DRAGON = new MusicSituation(Place.Situation.DRAGON_FIGHT, 0, 0, true);
    private static final MusicSituation UNDER_WATER = new MusicSituation(Place.Situation.UNDER_WATER, 10, 20, false);

    private final PlayerRig rig = new PlayerRig(CLARK, SWEDEN, CAT);
    private final Set<String> blocked = new HashSet<>();
    private final SituationalMusic music = new SituationalMusic(
            place -> rig.catalog.playedAt(place).stream().map(Track::id).toList(),
            rig.player,
            id -> !blocked.contains(id),
            rig.events,
            new Random(7));
    private final List<AutoMusicChanged> told = new ArrayList<>();

    @BeforeEach
    void placeTheTracks() {
        rig.placeAt("minecraft:music.game", CLARK, SWEDEN);
        rig.events.subscribe(AutoMusicChanged.class, Runnable::run, told::add);
    }

    @Test
    void waitsLikeTheGameThenPlaysATrackOfTheSituation() {
        tick(SURVIVAL, 19);
        assertThat(rig.player.playing()).isEmpty();

        tick(SURVIVAL, 1);

        assertThat(playing()).isIn(CLARK, SWEDEN);
        assertThat(music.playing())
                .hasValueSatisfying(auto -> assertThat(auto.place()).isEqualTo(Place.Situation.SURVIVAL));
        assertThat(told.getLast().track()).isNotNull();
    }

    @Test
    void leavesASilenceAfterATrackEnds() {
        tick(SURVIVAL, 20);
        String first = playing();
        rig.player.stop();

        tick(SURVIVAL, 9);
        assertThat(rig.player.playing()).isEmpty();
        assertThat(told.getLast().track()).isNull();
        tick(SURVIVAL, 12);

        assertThat(playing()).isNotEqualTo(first);
    }

    @Test
    void neverPlaysABlockedTrack() {
        blocked.add(CLARK);

        tick(SURVIVAL, 20);

        assertThat(playing()).isEqualTo(SWEDEN);
    }

    @Test
    void stopsItsTrackWhereTheGameHasNoMusic() {
        tick(SURVIVAL, 20);

        music.tick(null, Interruption.EXCEPTIONAL, true);

        assertThat(rig.player.playing()).isEmpty();
        assertThat(music.playing()).isEmpty();
    }

    @Test
    void letsItsTrackPlayOnWhenTheSituationChanges() {
        tick(SURVIVAL, 20);
        String first = playing();

        tick(UNDER_WATER, 5);

        assertThat(playing()).isEqualTo(first);
    }

    @Test
    void cutsItsTrackForASituationThatCutsTheMusic() {
        rig.placeAt("minecraft:music.dragon", CAT);
        tick(SURVIVAL, 20);

        tick(DRAGON, 2);

        assertThat(playing()).isEqualTo(CAT);
    }

    @Test
    void neverStartsOverWhatTheListenerPlays() {
        rig.player.play(CAT);

        tick(SURVIVAL, 100);

        assertThat(playing()).isEqualTo(CAT);
        assertThat(music.playing()).isEmpty();
    }

    @Test
    void cutsWhatTheListenerPlaysOnlyWhereTheGameCutsTheMusicByDefault() {
        rig.placeAt("minecraft:music.dragon", CLARK);
        tick(SURVIVAL, 1);
        rig.player.play(CAT);

        tick(UNDER_WATER, 5);
        assertThat(playing()).isEqualTo(CAT);

        tick(DRAGON, 2);
        assertThat(playing()).isEqualTo(CLARK);
    }

    @Test
    void neverCutsWhatTheListenerPlaysWhenAskedNotTo() {
        rig.placeAt("minecraft:music.dragon", CLARK);
        rig.player.play(CAT);

        for (int ticks = 0; ticks < 5; ticks++) {
            music.tick(DRAGON, Interruption.NEVER, true);
        }

        assertThat(playing()).isEqualTo(CAT);
    }

    @Test
    void cutsWhatTheListenerPlaysOnEveryChangeWhenAskedTo() {
        rig.placeAt("minecraft:music.under_water", CLARK);
        music.tick(SURVIVAL, Interruption.ALWAYS, true);
        rig.player.play(CAT);

        for (int ticks = 0; ticks < 20; ticks++) {
            music.tick(UNDER_WATER, Interruption.ALWAYS, true);
        }

        assertThat(playing()).isEqualTo(CLARK);
    }

    @Test
    void startsNothingWhileItMayNot() {
        for (int ticks = 0; ticks < 200; ticks++) {
            music.tick(SURVIVAL, Interruption.EXCEPTIONAL, false);
        }

        assertThat(rig.player.playing()).isEmpty();
    }

    @Test
    void skipsToAnotherTrackOfTheSituation() {
        tick(SURVIVAL, 20);
        String first = playing();

        assertThat(music.skip()).isTrue();

        assertThat(playing()).isNotEqualTo(first);
    }

    @Test
    void skipsNothingTheListenerPlays() {
        rig.player.play(CAT);

        assertThat(music.skip()).isFalse();
        assertThat(playing()).isEqualTo(CAT);
    }

    private void tick(MusicSituation situation, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            music.tick(situation, Interruption.EXCEPTIONAL, true);
        }
    }

    private String playing() {
        return rig.player.playing().map(Track::id).orElse("nothing");
    }
}
