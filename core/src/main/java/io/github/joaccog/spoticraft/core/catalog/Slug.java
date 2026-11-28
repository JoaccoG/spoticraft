package io.github.joaccog.spoticraft.core.catalog;

import java.text.Normalizer;
import java.util.Locale;

/** Turns a name into an ID the way the dataset writes its IDs, such as {@code lena-raine} for "Lena Raine". */
final class Slug {
    private Slug() {}

    static String of(String name) {
        String plain = Normalizer.normalize(name, Normalizer.Form.NFKD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT);
        String slug = plain.replaceAll("[^\\p{L}\\p{N}]+", "-").replaceAll("^-+|-+$", "");
        return slug.isEmpty() ? "-" : slug;
    }
}
