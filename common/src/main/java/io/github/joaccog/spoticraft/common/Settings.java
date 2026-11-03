package io.github.joaccog.spoticraft.common;

/**
 * What the player sets in {@code config/spoticraft.json}.
 *
 * @param library where the player's library lives
 */
public record Settings(Library library) {
    public static Settings defaults() {
        return new Settings(Library.GLOBAL);
    }

    /** Where the player's library lives (ADR-0007). */
    public enum Library {
        /** In the operating system's data folder, shared by every launcher instance. */
        GLOBAL,
        /** In this instance's folder, apart from every other instance. */
        INSTANCE
    }
}
