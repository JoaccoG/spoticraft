package io.github.joaccog.spoticraft.fabric;

import io.github.joaccog.spoticraft.common.PlayerCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

/** Shows command results through Fabric API's client command source. */
final class FabricCommandFeedback implements PlayerCommands.Feedback<FabricClientCommandSource> {
    @Override
    public void success(FabricClientCommandSource source, Component message) {
        source.sendFeedback(message);
    }

    @Override
    public void failure(FabricClientCommandSource source, Component message) {
        source.sendError(message);
    }
}
