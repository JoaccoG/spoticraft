package io.github.joaccog.spoticraft.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class GameMusicTest {
    private static final String CREDITS = "minecraft:music.credits";
    private static final String DRAGON = "minecraft:music.dragon";
    private static final String GAME = "minecraft:music.game";

    private boolean playing;
    private int stops;
    private final GameMusic music = new GameMusic(() -> playing, () -> {
        stops++;
        playing = false;
    });

    @Test
    void keepsTheGameQuietWhileSpoticraftPlays() {
        playing = true;

        assertThat(music.letsGamePlay(GAME)).isFalse();
        assertThat(stops).isZero();

        playing = false;
        assertThat(music.letsGamePlay(GAME)).isTrue();
    }

    @Test
    void stopsTheTrackWhenTheCreditsBegin() {
        playing = true;

        assertThat(music.letsGamePlay(CREDITS)).isTrue();

        assertThat(stops).isEqualTo(1);
    }

    @Test
    void stopsTheTrackOnceWhenTheDragonFightBegins() {
        playing = true;
        music.letsGamePlay(GAME);

        assertThat(music.letsGamePlay(DRAGON)).isTrue();
        playing = true;

        assertThat(music.letsGamePlay(DRAGON))
                .as("a track picked during the fight")
                .isFalse();
        assertThat(stops).isEqualTo(1);
    }

    @Test
    void stopsTheTrackAgainForTheNextFight() {
        playing = true;
        music.letsGamePlay(DRAGON);
        music.letsGamePlay(GAME);
        playing = true;

        music.letsGamePlay(DRAGON);

        assertThat(stops).isEqualTo(2);
    }

    @Test
    void letsTheGamePlayNothingWhereItHasNoMusic() {
        assertThat(music.letsGamePlay(null)).isTrue();
        assertThat(stops).isZero();
    }
}
