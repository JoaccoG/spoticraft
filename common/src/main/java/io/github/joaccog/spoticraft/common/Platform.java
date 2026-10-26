package io.github.joaccog.spoticraft.common;

/** The mod loader Spoticraft runs on. Each loader binds its own implementation in its component. */
public interface Platform {
    /** The loader's display name, for example {@code Fabric}. */
    String name();
}
