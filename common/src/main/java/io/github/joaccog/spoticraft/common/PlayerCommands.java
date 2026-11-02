package io.github.joaccog.spoticraft.common;

import com.mojang.brigadier.Message;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import io.github.joaccog.spoticraft.core.catalog.Catalog;
import io.github.joaccog.spoticraft.core.catalog.Track;
import io.github.joaccog.spoticraft.core.playback.Player;
import jakarta.inject.Inject;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * The client commands that drive the player until the library screen exists: {@code /spoticraft play <track>}, which
 * suggests every track in the catalog with its title, and {@code /spoticraft stop}. Each loader registers the tree
 * with its own command source.
 */
public final class PlayerCommands {
    private static final int SUCCESS = 1;
    private static final int FAILURE = 0;

    private final Player player;
    private final Catalog catalog;

    @Inject
    PlayerCommands(Player player, Catalog catalog) {
        this.player = player;
        this.catalog = catalog;
    }

    public <S> LiteralArgumentBuilder<S> tree(Feedback<S> feedback) {
        return LiteralArgumentBuilder.<S>literal(Spoticraft.MOD_ID)
                .then(LiteralArgumentBuilder.<S>literal("play")
                        .then(RequiredArgumentBuilder.<S, Identifier>argument("track", IdentifierArgument.id())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggestResource(
                                        catalog.tracks(), builder, PlayerCommands::id, PlayerCommands::title))
                                .executes(context -> play(
                                        context.getSource(),
                                        context.getArgument("track", Identifier.class),
                                        feedback))))
                .then(LiteralArgumentBuilder.<S>literal("stop")
                        .executes(context -> stop(context.getSource(), feedback)));
    }

    private <S> int play(S source, Identifier trackId, Feedback<S> feedback) {
        String id = trackId.toString();
        if (!player.play(id)) {
            feedback.failure(source, Component.translatable("commands.spoticraft.play.unknown", id));
            return FAILURE;
        }
        String title = catalog.track(id).map(Track::title).orElse(id);
        feedback.success(source, Component.translatable("commands.spoticraft.play.success", title));
        return SUCCESS;
    }

    private <S> int stop(S source, Feedback<S> feedback) {
        if (!player.stop()) {
            feedback.failure(source, Component.translatable("commands.spoticraft.stop.idle"));
            return FAILURE;
        }
        feedback.success(source, Component.translatable("commands.spoticraft.stop.success"));
        return SUCCESS;
    }

    private static Identifier id(Track track) {
        return Identifier.parse(track.id());
    }

    private static Message title(Track track) {
        return Component.literal(track.title());
    }

    /** How a loader's command source shows the result of a command to the player. */
    public interface Feedback<S> {
        void success(S source, Component message);

        void failure(S source, Component message);
    }
}
