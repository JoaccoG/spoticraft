package io.github.joaccog.spoticraft.core.collections;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PlaylistSortTest {
    @Test
    void goesRoundTheSorts() {
        assertThat(PlaylistSort.RECENT.next()).isEqualTo(PlaylistSort.NAME);
        assertThat(PlaylistSort.NAME.next()).isEqualTo(PlaylistSort.CUSTOM);
        assertThat(PlaylistSort.CUSTOM.next()).isEqualTo(PlaylistSort.RECENT);
    }
}
