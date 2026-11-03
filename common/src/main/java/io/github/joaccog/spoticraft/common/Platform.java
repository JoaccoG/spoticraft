package io.github.joaccog.spoticraft.common;

import java.nio.file.Path;

/** The mod loader Spoticraft runs on. Each loader binds its own implementation in its component. */
public interface Platform {
    /** The loader's display name, for example {@code Fabric}. */
    String name();

    /** The folder of this game instance, which holds its saves, mods and config. */
    Path gameDirectory();

    /** The folder of this instance where mods keep their configuration files. */
    Path configDirectory();

    /** Whether the game runs from a development environment, such as {@code runClient}, instead of a launcher. */
    boolean development();
}
