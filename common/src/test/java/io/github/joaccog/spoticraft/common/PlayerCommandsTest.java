package io.github.joaccog.spoticraft.common;

import static org.assertj.core.api.Assertions.assertThat;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestion;
import io.github.joaccog.spoticraft.api.source.SourceTrack;
import io.github.joaccog.spoticraft.api.source.TrackSource;
import io.github.joaccog.spoticraft.core.catalog.Catalog;
import io.github.joaccog.spoticraft.core.catalog.Dataset;
import io.github.joaccog.spoticraft.core.catalog.Placements;
import io.github.joaccog.spoticraft.core.catalog.Track;
import io.github.joaccog.spoticraft.core.event.ExecutorEventBus;
import io.github.joaccog.spoticraft.core.playback.AudioOutput;
import io.github.joaccog.spoticraft.core.playback.AudioPipeline;
import io.github.joaccog.spoticraft.core.playback.DspChain;
import io.github.joaccog.spoticraft.core.playback.PlaybackStream;
import io.github.joaccog.spoticraft.core.playback.Player;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PlayerCommandsTest {
    private static final String SWEDEN = "minecraft:music/game/sweden";

    private final ExecutorEventBus events = new ExecutorEventBus(Runnable::run, (event, failure) -> {
        throw new AssertionError("A handler failed on " + event, failure);
    });
    private final Catalog catalog = new Catalog(Set.of(new Tracks(List.of(SWEDEN, "minecraft:records/cat"))), events);
    /** Opens nothing, so tracks stay in their opening step: the commands only need to start them. */
    private final AudioPipeline pipeline =
            new AudioPipeline(Set.of(trackId -> Optional.empty()), Set.of(), new DspChain(Set.of()), task -> {});

    private final Player player = new Player(catalog, pipeline, new SilentOutput(), events, InstantSource.system());
    private final CommandDispatcher<Source> dispatcher = new CommandDispatcher<>();
    private final Source source = new Source();

    @BeforeEach
    void setUp() {
        catalog.refresh(Dataset.empty(), Placements.none());
        dispatcher.register(new PlayerCommands(player, catalog).tree(new Recorder()));
    }

    @Test
    void playsATrackAndSaysItsTitle() throws CommandSyntaxException {
        int result = dispatcher.execute("spoticraft play " + SWEDEN, source);

        assertThat(result).isEqualTo(1);
        assertThat(source.successes).containsExactly("commands.spoticraft.play.success [Sweden]");
    }

    @Test
    void refusesATrackOutsideTheCatalog() throws CommandSyntaxException {
        int result = dispatcher.execute("spoticraft play minecraft:records/unknown", source);

        assertThat(result).isZero();
        assertThat(source.failures).containsExactly("commands.spoticraft.play.unknown [minecraft:records/unknown]");
    }

    @Test
    void saysWhenThereIsNothingToStop() throws CommandSyntaxException {
        int result = dispatcher.execute("spoticraft stop", source);

        assertThat(result).isZero();
        assertThat(source.failures).containsExactly("commands.spoticraft.stop.idle []");
    }

    @Test
    void suggestsTheTracksOfTheCatalogWithTheirTitles() {
        var suggestions = dispatcher
                .getCompletionSuggestions(dispatcher.parse("spoticraft play minecraft:music/", source))
                .join()
                .getList();

        assertThat(suggestions).extracting(Suggestion::getText).containsExactly(SWEDEN);
        assertThat(suggestions.getFirst().getTooltip().getString()).isEqualTo("Sweden");
    }

    private static String describe(Component message) {
        TranslatableContents contents = (TranslatableContents) message.getContents();
        return contents.getKey() + " " + List.of(contents.getArgs());
    }

    private static final class Source {
        private final List<String> successes = new ArrayList<>();
        private final List<String> failures = new ArrayList<>();
    }

    private static final class Recorder implements PlayerCommands.Feedback<Source> {
        @Override
        public void success(Source source, Component message) {
            source.successes.add(describe(message));
        }

        @Override
        public void failure(Source source, Component message) {
            source.failures.add(describe(message));
        }
    }

    private static final class SilentOutput implements AudioOutput {
        @Override
        public CompletableFuture<Void> start(Track track, PlaybackStream stream) {
            return new CompletableFuture<>();
        }

        @Override
        public void stop() {}
    }

    private record Tracks(List<String> ids) implements TrackSource {
        @Override
        public String id() {
            return "minecraft";
        }

        @Override
        public List<SourceTrack> tracks() {
            return ids.stream().map(SourceTrack::new).toList();
        }
    }
}
