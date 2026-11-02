package io.github.joaccog.spoticraft.neoforge;

import io.github.joaccog.spoticraft.common.PlayerCommands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;

/** Shows command results through the command source NeoForge gives client commands. */
final class NeoForgeCommandFeedback implements PlayerCommands.Feedback<CommandSourceStack> {
    @Override
    public void success(CommandSourceStack source, Component message) {
        source.sendSuccess(() -> message, false);
    }

    @Override
    public void failure(CommandSourceStack source, Component message) {
        source.sendFailure(message);
    }
}
