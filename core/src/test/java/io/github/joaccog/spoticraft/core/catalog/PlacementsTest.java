package io.github.joaccog.spoticraft.core.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.core.catalog.Placements.SoundEntry;
import java.util.List;
import org.junit.jupiter.api.Test;

class PlacementsTest {
    private static final String SWEDEN = "minecraft:music/game/sweden";
    private static final String ARIA_MATH = "minecraft:music/game/creative/aria_math";

    @Test
    void placesEachFileWhereItsEventsPlay() {
        Placements placements = Placements.builder()
                .event("minecraft:music.game", false, List.of(file(SWEDEN)))
                .event("minecraft:music.overworld.forest", false, List.of(file(SWEDEN)))
                .build();

        assertThat(placements.of(SWEDEN))
                .containsExactly(Place.Situation.SURVIVAL, new Place.Biome("minecraft:forest"));
        assertThat(placements.of("minecraft:music/game/clark")).isEmpty();
    }

    @Test
    void followsTheEventsAnEventLists() {
        Placements placements = Placements.builder()
                .event("minecraft:music.game", false, List.of(file(SWEDEN)))
                .event("minecraft:music.creative", false, List.of(event("minecraft:music.game"), file(ARIA_MATH)))
                .build();

        assertThat(placements.of(SWEDEN)).containsExactly(Place.Situation.SURVIVAL, Place.Situation.CREATIVE);
        assertThat(placements.of(ARIA_MATH)).containsExactly(Place.Situation.CREATIVE);
    }

    @Test
    void addsTheEntriesOfHigherPacksUnlessTheyReplaceThem() {
        Placements added = Placements.builder()
                .event("minecraft:music.menu", false, List.of(file(SWEDEN)))
                .event("minecraft:music.menu", false, List.of(file(ARIA_MATH)))
                .build();
        Placements replaced = Placements.builder()
                .event("minecraft:music.menu", false, List.of(file(SWEDEN)))
                .event("minecraft:music.menu", true, List.of(file(ARIA_MATH)))
                .build();

        assertThat(added.of(SWEDEN)).containsExactly(Place.Situation.MENU);
        assertThat(replaced.of(SWEDEN)).isEmpty();
        assertThat(replaced.of(ARIA_MATH)).containsExactly(Place.Situation.MENU);
    }

    @Test
    void stopsAtEventsThatListEachOther() {
        Placements placements = Placements.builder()
                .event("othermod:a", false, List.of(event("othermod:b"), file(SWEDEN)))
                .event("othermod:b", false, List.of(event("othermod:a")))
                .build();

        assertThat(placements.of(SWEDEN)).containsExactly(new Place.Other("othermod:a"), new Place.Other("othermod:b"));
    }

    @Test
    void ignoresEventsThatNoPackDefines() {
        Placements placements = Placements.builder()
                .event("minecraft:music.end", false, List.of(event("othermod:missing"), file(SWEDEN)))
                .build();

        assertThat(placements.of(SWEDEN)).containsExactly(Place.Situation.END);
    }

    @Test
    void knowsNothingWhenEmpty() {
        assertThat(Placements.none().of(SWEDEN)).isEmpty();
    }

    private static SoundEntry file(String track) {
        return new SoundEntry.File(track);
    }

    private static SoundEntry event(String id) {
        return new SoundEntry.Event(id);
    }
}
