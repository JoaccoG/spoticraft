package io.github.joaccog.spoticraft.core.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class DatasetTest {
    private static final Composer C418 = new Composer("c418", "C418");
    private static final Composer LENA = new Composer("lena-raine", "Lena Raine");
    private static final Tag CALM = new Tag("calm", TagKind.MOOD, "Calm", "Quiet music");
    private static final String CLARK = "minecraft:music/game/clark";
    private static final String PIGSTEP = "minecraft:records/pigstep";

    private final Dataset.Builder builder =
            Dataset.builder().composers(List.of(C418, LENA)).tags(List.of(CALM));

    @Test
    void isEmptyWithoutAlbums() {
        assertThat(Dataset.empty().size()).isZero();
        assertThat(builder.build().track(CLARK)).isEmpty();
    }

    @Test
    void resolvesTheAlbumComposersAndTagsOfEveryTrack() {
        builder.album(album("volume-alpha", List.of("c418"), track(CLARK, "Clark", List.of(), List.of("calm"))));

        assertThat(builder.build().track(CLARK))
                .contains(new TrackMetadata(
                        "Clark", new Album("volume-alpha", "volume-alpha", 2011), List.of(C418), List.of(CALM), "1.0"));
        assertThat(builder.problems()).isEmpty();
    }

    @Test
    void givesATrackItsOwnComposersOverTheAlbums() {
        builder.album(
                album("nether-update", List.of("c418"), track(PIGSTEP, "Pigstep", List.of("lena-raine"), List.of())));

        assertThat(builder.build().track(PIGSTEP))
                .hasValueSatisfying(track -> assertThat(track.composers()).containsExactly(LENA));
    }

    @Test
    void leavesOutUnknownReferencesAndReportsThem() {
        builder.album(
                album("volume-alpha", List.of("c418", "nobody"), track(CLARK, "Clark", List.of(), List.of("loud"))));

        Dataset dataset = builder.build();

        assertThat(dataset.track(CLARK)).hasValueSatisfying(track -> {
            assertThat(track.composers()).containsExactly(C418);
            assertThat(track.tags()).isEmpty();
        });
        assertThat(builder.problems())
                .containsExactly(
                        "volume-alpha refers to the unknown composer nobody",
                        CLARK + " refers to the unknown tag loud");
    }

    @Test
    void keepsATrackThatTwoAlbumsListInTheFirstAlbum() {
        builder.album(album("volume-beta", List.of("c418"), track(CLARK, "Clark again", List.of(), List.of())));
        builder.album(album("volume-alpha", List.of("c418"), track(CLARK, "Clark", List.of(), List.of())));

        assertThat(builder.build().track(CLARK))
                .hasValueSatisfying(track -> assertThat(track.album().id()).isEqualTo("volume-alpha"));
        assertThat(builder.problems())
                .containsExactly("Album volume-beta lists track " + CLARK + ", which album volume-alpha already has");
    }

    @Test
    void letsLaterFilesReplaceComposersTagsAndAlbumsWithTheSameId() {
        builder.composers(List.of(new Composer("c418", "Daniel Rosenfeld")));
        builder.tags(List.of(new Tag("calm", TagKind.MOOD, "Peaceful", "Very quiet music")));
        builder.album(album("volume-alpha", List.of("c418"), track(CLARK, "Clark", List.of(), List.of())));
        builder.album(
                album("volume-alpha", List.of("c418"), track(CLARK, "Clark (remastered)", List.of(), List.of("calm"))));

        assertThat(builder.build().track(CLARK)).hasValueSatisfying(track -> {
            assertThat(track.title()).isEqualTo("Clark (remastered)");
            assertThat(track.composers()).containsExactly(new Composer("c418", "Daniel Rosenfeld"));
            assertThat(track.tags()).containsExactly(new Tag("calm", TagKind.MOOD, "Peaceful", "Very quiet music"));
        });
    }

    private static DatasetAlbum album(String id, List<String> composers, DatasetTrack... tracks) {
        return new DatasetAlbum(id, id, 2011, composers, List.of(tracks));
    }

    private static DatasetTrack track(String id, String title, List<String> composers, List<String> tags) {
        return new DatasetTrack(id, title, "1.0", composers, tags);
    }
}
