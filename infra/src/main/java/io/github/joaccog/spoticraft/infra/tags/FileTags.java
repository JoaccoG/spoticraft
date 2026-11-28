package io.github.joaccog.spoticraft.infra.tags;

import io.github.joaccog.spoticraft.api.source.TrackTags;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Gathers what the tags of one file say as a reader finds it. The first value of a field wins, except for the
 * artists, which add up. Of the pictures it keeps the front cover, or else the first picture.
 */
final class FileTags {
    private @Nullable String title;
    private final List<String> artists = new ArrayList<>();
    private @Nullable String album;
    private @Nullable Integer year;
    private @Nullable Integer number;
    private @Nullable Picture cover;
    private boolean frontCover;

    void title(String value) {
        if (title == null && !value.isBlank()) {
            title = value.strip();
        }
    }

    void artist(String value) {
        String artist = value.strip();
        if (!artist.isEmpty() && !artists.contains(artist)) {
            artists.add(artist);
        }
    }

    void album(String value) {
        if (album == null && !value.isBlank()) {
            album = value.strip();
        }
    }

    /** Takes the year from a date such as {@code 2021}, {@code 2021-05-02} or {@code 2021-05-02T10:00}. */
    void date(String value) {
        String date = value.strip();
        if (year == null && date.length() >= 4 && date.substring(0, 4).chars().allMatch(Character::isDigit)) {
            year = Integer.parseInt(date.substring(0, 4));
        }
    }

    /** Takes the number from {@code 3} or from {@code 3/12}, which also tells how many tracks the album has. */
    void number(String value) {
        String text = value.strip();
        int slash = text.indexOf('/');
        String digits = slash < 0 ? text : text.substring(0, slash).strip();
        if (number == null
                && !digits.isEmpty()
                && digits.length() < 6
                && digits.chars().allMatch(Character::isDigit)) {
            int parsed = Integer.parseInt(digits);
            if (parsed > 0) {
                number = parsed;
            }
        }
    }

    void picture(int type, String mimeType, byte[] data) {
        if (data.length == 0 || frontCover) {
            return;
        }
        if (type == Picture.FRONT_COVER || cover == null) {
            cover = new Picture(mimeType.isBlank() ? "image/jpeg" : mimeType, data);
            frontCover = type == Picture.FRONT_COVER;
        }
    }

    TrackTags tags() {
        return new TrackTags(title, artists, album, year, number);
    }

    @Nullable
    Picture cover() {
        return cover;
    }
}
