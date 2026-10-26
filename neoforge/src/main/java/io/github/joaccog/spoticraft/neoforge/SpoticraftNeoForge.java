package io.github.joaccog.spoticraft.neoforge;

import io.github.joaccog.spoticraft.common.Spoticraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

/** NeoForge client entry point. Spoticraft is client-only, so it never loads on a dedicated server. */
@Mod(value = Spoticraft.MOD_ID, dist = Dist.CLIENT)
public final class SpoticraftNeoForge {
    public SpoticraftNeoForge() {
        DaggerNeoForgeComponent.create().spoticraft().start();
    }
}
