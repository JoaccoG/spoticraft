package io.github.joaccog.spoticraft.core.collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class PlaylistTest {
    private static final String SWEDEN = "minecraft:music/game/sweden";
    private static final String CAT = "minecraft:records/cat";
    private static final String WET_HANDS = "minecraft:music/game/wet_hands";
    private static final Instant MADE = Instant.parse("2026-11-07T23:00:00Z");

    private final Playlist building = new Playlist("p1", "Building", MADE, List.of(SWEDEN, CAT, WET_HANDS));

    @Test
    void trimsItsName() {
        assertThat(new Playlist("p1", "  Building  ", MADE, List.of()).name()).isEqualTo("Building");
    }

    @Test
    void needsAName() {
        assertThatThrownBy(() -> new Playlist("p1", "   ", MADE, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void refusesANameTooLong() {
        assertThatThrownBy(() -> new Playlist("p1", "a".repeat(Playlist.NAME_LIMIT + 1), MADE, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void keepsEverythingElseWhenRenamed() {
        assertThat(building.renamed("Night build"))
                .isEqualTo(new Playlist("p1", "Night build", MADE, List.of(SWEDEN, CAT, WET_HANDS)));
    }

    @Test
    void addsATrackAfterTheLastEvenWhenItHasItAlready() {
        assertThat(building.plus(SWEDEN).tracks()).containsExactly(SWEDEN, CAT, WET_HANDS, SWEDEN);
    }

    @Test
    void knowsATrackByItsPlace() {
        assertThat(building.has(1, CAT)).isTrue();
        assertThat(building.has(0, CAT)).isFalse();
        assertThat(building.has(3, CAT)).isFalse();
        assertThat(building.has(-1, CAT)).isFalse();
    }

    @Test
    void takesOutTheTrackAtAPlace() {
        assertThat(building.plus(SWEDEN).minus(3).tracks()).containsExactly(SWEDEN, CAT, WET_HANDS);
    }

    @Test
    void movesATrackDownShiftingTheOnesInBetween() {
        assertThat(building.moved(0, 2).tracks()).containsExactly(CAT, WET_HANDS, SWEDEN);
    }

    @Test
    void movesATrackUpShiftingTheOnesInBetween() {
        assertThat(building.moved(2, 0).tracks()).containsExactly(WET_HANDS, SWEDEN, CAT);
    }
}
