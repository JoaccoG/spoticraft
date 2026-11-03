package io.github.joaccog.spoticraft.infra.storage;

import java.nio.file.Path;

/** The folder that holds the player's library (ADR-0007). The game side decides where it is. */
public interface DataDirectory {
    Path path();
}
