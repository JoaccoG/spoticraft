package io.github.joaccog.spoticraft.infra.tags;

import java.util.Arrays;
import org.jspecify.annotations.Nullable;

/** A picture embedded in a music file, such as its cover. */
public final class Picture {
    /** The picture type that tagging formats give the front cover of an album. */
    static final int FRONT_COVER = 3;

    private final String mimeType;
    private final byte[] data;

    /**
     * @param mimeType the format of the picture, such as {@code image/png}
     * @param data the picture's bytes
     */
    public Picture(String mimeType, byte[] data) {
        this.mimeType = mimeType;
        this.data = data.clone();
    }

    public String mimeType() {
        return mimeType;
    }

    /** A copy of the picture's bytes. */
    public byte[] data() {
        return data.clone();
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof Picture picture
                && mimeType.equals(picture.mimeType)
                && Arrays.equals(data, picture.data);
    }

    @Override
    public int hashCode() {
        return 31 * mimeType.hashCode() + Arrays.hashCode(data);
    }

    @Override
    public String toString() {
        return "Picture[" + mimeType + ", " + data.length + " bytes]";
    }
}
