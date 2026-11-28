package io.github.joaccog.spoticraft.core.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SlugTest {
    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "Lena Raine | lena-raine",
                "C418 | c418",
                "Aaron Cherof | aaron-cherof",
                "  Beyoncé & Jay-Z!  | beyonce-jay-z",
                "坂本龍一 | 坂本龍一",
                "!!! | -"
            })
    void writesNamesTheWayTheDatasetWritesIds(String name, String slug) {
        assertThat(Slug.of(name)).isEqualTo(slug);
    }
}
