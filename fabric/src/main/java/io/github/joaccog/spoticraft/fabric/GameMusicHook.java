package io.github.joaccog.spoticraft.fabric;

import io.github.joaccog.spoticraft.common.GameMusic;
import org.jspecify.annotations.Nullable;

/**
 * Lets the mixin on {@code Minecraft} reach {@link GameMusic}. Mixins cannot be injected, so the entry point hands it
 * over once the component exists. Until then the game's music plays as usual.
 */
public final class GameMusicHook {
    private static volatile @Nullable GameMusic gameMusic;

    private GameMusicHook() {}

    static void use(GameMusic music) {
        gameMusic = music;
    }

    public static boolean muted() {
        GameMusic music = gameMusic;
        return music != null && music.muted();
    }
}
