package io.github.joaccog.spoticraft.core.collections;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.joaccog.spoticraft.core.event.ExecutorEventBus;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class LikesTest {
    private static final String SWEDEN = "minecraft:music/game/sweden";
    private static final String CAT = "minecraft:records/cat";
    private static final String KEY = "minecraft:music/game/key";

    private final List<Throwable> failures = new ArrayList<>();
    private final ExecutorEventBus events =
            new ExecutorEventBus(Runnable::run, (event, failure) -> failures.add(failure));
    private final SavedTracks store = new SavedTracks();
    private final List<LikesChanged> told = new ArrayList<>();

    private Likes started() {
        Likes likes = new Likes(store, events);
        events.subscribe(LikesChanged.class, Runnable::run, told::add);
        likes.start();
        return likes;
    }

    @Test
    void takesBackTheSavedLikes() {
        store.save(List.of(CAT, SWEDEN));

        Likes likes = started();

        assertThat(likes.liked()).containsExactly(CAT, SWEDEN);
        assertThat(told.getLast().liked()).containsExactly(CAT, SWEDEN);
    }

    @Test
    void putsANewLikeFirstAndSavesIt() {
        Likes likes = started();

        likes.like(SWEDEN);
        likes.like(CAT);

        assertThat(likes.liked()).containsExactly(CAT, SWEDEN);
        assertThat(store.saved).containsExactly(CAT, SWEDEN);
        assertThat(likes.likes(CAT)).isTrue();
        assertThat(likes.likes(KEY)).isFalse();
    }

    @Test
    void likesATrackOnce() {
        Likes likes = started();
        likes.like(SWEDEN);
        likes.like(CAT);

        assertThat(likes.like(SWEDEN)).isFalse();

        assertThat(likes.liked()).containsExactly(CAT, SWEDEN);
    }

    @Test
    void takesALikeBack() {
        Likes likes = started();
        likes.like(SWEDEN);

        assertThat(likes.unlike(SWEDEN)).isTrue();
        assertThat(likes.unlike(SWEDEN)).isFalse();

        assertThat(likes.liked()).isEmpty();
        assertThat(store.saved).isEmpty();
        assertThat(told.getLast().liked()).isEmpty();
    }

    @Test
    void movesALikedTrack() {
        Likes likes = started();
        likes.like(KEY);
        likes.like(CAT);
        likes.like(SWEDEN);

        assertThat(likes.move(0, 2, SWEDEN)).isTrue();

        assertThat(likes.liked()).containsExactly(CAT, KEY, SWEDEN);
        assertThat(store.saved).containsExactly(CAT, KEY, SWEDEN);
    }

    @Test
    void leavesATrackThatMovedMeanwhileWhereItIs() {
        Likes likes = started();
        likes.like(CAT);
        likes.like(SWEDEN);

        assertThat(likes.move(0, 1, CAT)).isFalse();
        assertThat(likes.move(0, 2, SWEDEN)).isFalse();

        assertThat(likes.liked()).containsExactly(SWEDEN, CAT);
        assertThat(failures).isEmpty();
    }
}
