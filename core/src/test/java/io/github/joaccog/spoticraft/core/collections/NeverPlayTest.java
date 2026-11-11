package io.github.joaccog.spoticraft.core.collections;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.core.event.ExecutorEventBus;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class NeverPlayTest {
    private static final String SWEDEN = "minecraft:music/game/sweden";
    private static final String CAT = "minecraft:records/cat";

    private final List<Throwable> failures = new ArrayList<>();
    private final ExecutorEventBus events =
            new ExecutorEventBus(Runnable::run, (event, failure) -> failures.add(failure));
    private final SavedTracks store = new SavedTracks();
    private final List<NeverPlayChanged> told = new ArrayList<>();

    private NeverPlay started() {
        NeverPlay neverPlay = new NeverPlay(store, events);
        events.subscribe(NeverPlayChanged.class, Runnable::run, told::add);
        neverPlay.start();
        return neverPlay;
    }

    @Test
    void takesBackTheSavedList() {
        store.save(List.of(CAT));

        NeverPlay neverPlay = started();

        assertThat(neverPlay.blocks(CAT)).isTrue();
        assertThat(told.getLast().blocked()).containsExactly(CAT);
    }

    @Test
    void blocksATrackOnceTheLatestFirst() {
        NeverPlay neverPlay = started();

        neverPlay.block(SWEDEN);
        neverPlay.block(CAT);

        assertThat(neverPlay.block(SWEDEN)).isFalse();
        assertThat(neverPlay.blocked()).containsExactly(CAT, SWEDEN);
        assertThat(store.saved).containsExactly(CAT, SWEDEN);
    }

    @Test
    void letsATrackPlayAgain() {
        NeverPlay neverPlay = started();
        neverPlay.block(SWEDEN);

        assertThat(neverPlay.allow(SWEDEN)).isTrue();
        assertThat(neverPlay.allow(SWEDEN)).isFalse();

        assertThat(neverPlay.blocks(SWEDEN)).isFalse();
        assertThat(store.saved).isEmpty();
        assertThat(told.getLast().blocked()).isEmpty();
        assertThat(failures).isEmpty();
    }
}
