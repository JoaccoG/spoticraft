package io.github.joaccog.spoticraft.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.joaccog.spoticraft.fabric.GameMusicHook;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.Music;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Hands the music the game picks to Spoticraft, which gives the game none while it plays a track and stops its track
 * for the credits and the dragon fight. NeoForge does the same through its {@code SelectMusicEvent}.
 */
@Mixin(Minecraft.class)
@SuppressWarnings("UnusedMethod") // Mixin calls the handlers.
abstract class MinecraftMixin {
    @ModifyReturnValue(method = "getSituationalMusic", at = @At("RETURN"))
    private @Nullable Music spoticraft$handOver(@Nullable Music music) {
        return GameMusicHook.select(music);
    }
}
