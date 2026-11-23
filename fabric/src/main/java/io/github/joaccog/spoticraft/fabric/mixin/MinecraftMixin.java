package io.github.joaccog.spoticraft.fabric.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.joaccog.spoticraft.fabric.GameMusicHook;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.Music;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Gives the game no music to pick while Spoticraft plays a track. The music manager then waits and picks again later,
 * as it does where the game has no music. NeoForge does the same through its {@code SelectMusicEvent}.
 */
@Mixin(Minecraft.class)
@SuppressWarnings("UnusedMethod") // Mixin calls the handlers.
abstract class MinecraftMixin {
    @ModifyReturnValue(method = "getSituationalMusic", at = @At("RETURN"))
    private @Nullable Music spoticraft$muteWhilePlaying(@Nullable Music music) {
        return GameMusicHook.muted() ? null : music;
    }
}
