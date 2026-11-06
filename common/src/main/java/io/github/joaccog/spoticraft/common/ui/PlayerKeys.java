package io.github.joaccog.spoticraft.common.ui;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.joaccog.spoticraft.common.Spoticraft;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

/**
 * Spoticraft's keys, in their own category of the Controls screen. They start unbound: every free key collides with
 * some popular mod, so each player picks their own. The menu buttons open the player meanwhile.
 */
@Singleton
public final class PlayerKeys {
    private static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(Identifier.fromNamespaceAndPath(Spoticraft.MOD_ID, "main"));

    private final KeyMapping openPlayer =
            new KeyMapping("key.spoticraft.open_player", InputConstants.UNKNOWN.getValue(), CATEGORY);
    private final PlayerScreens screens;

    @Inject
    PlayerKeys(PlayerScreens screens) {
        this.screens = screens;
    }

    /** The category each loader registers for the keys. */
    public KeyMapping.Category category() {
        return CATEGORY;
    }

    /** The keys each loader registers. */
    public List<KeyMapping> mappings() {
        return List.of(openPlayer);
    }

    /** Acts on the keys pressed since the last tick. The entry point calls it once per client tick. */
    public void tick() {
        while (openPlayer.consumeClick()) {
            screens.open();
        }
    }
}
