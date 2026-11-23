package io.github.joaccog.spoticraft.fabric;

import io.github.joaccog.spoticraft.common.GameMusic;
import net.minecraft.sounds.Music;
import org.jspecify.annotations.Nullable;

/**
 * Lets the mixin on {@code Minecraft} reach {@link GameMusic}. Mixins cannot be injected, so the entry point hands it
 * over once the component exists. Until then the game picks and plays its music as usual.
 */
public final class GameMusicHook {
    private static volatile @Nullable GameMusic gameMusic;

    private GameMusicHook() {}

    static void use(GameMusic music) {
        gameMusic = music;
    }

    /** Hands the music the game picks to Spoticraft, and returns what the game plays. */
    public static @Nullable Music select(@Nullable Music picked) {
        GameMusic music = gameMusic;
        return music == null ? picked : music.select(picked);
    }
}
