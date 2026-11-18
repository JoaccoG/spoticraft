package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.common.PlaceMusic;
import io.github.joaccog.spoticraft.core.catalog.Place;
import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * Where vanilla Minecraft plays its music: each situation and biome with music, how many tracks it plays, the silence
 * between them and the biomes that play it. Pointing at a place lists its biomes. Clicking it opens its tracks. The
 * list scrolls when it does not fit.
 */
final class GameMusicPanel extends AbstractWidget {
    private static final int ROW = 14;
    private static final int NOTE = 14;
    private static final int TRACKS_WIDTH = 56;
    private static final int SILENCE_WIDTH = 64;
    private static final int BIOMES_WIDTH = 64;
    private static final int TOOLTIP_WIDTH = 200;
    private static final int SCROLL_STEP = ROW * 3;

    private final Font font;
    private final Supplier<LibraryState> state;
    private final List<PlaceMusic> places;
    private final boolean inWorld;
    private final Consumer<Place> open;
    private double scroll;

    /**
     * @param places the places with music, as the game's rules set them
     * @param inWorld whether a world is open, which the biomes come from
     * @param open opens the tracks of a place
     */
    GameMusicPanel(
            Box box,
            Font font,
            Supplier<LibraryState> state,
            List<PlaceMusic> places,
            boolean inWorld,
            Consumer<Place> open) {
        super(box.x(), box.y(), box.width(), box.height(), Component.translatable("spoticraft.player.game_music"));
        this.font = font;
        this.state = state;
        this.places = sorted(places);
        this.inWorld = inWorld;
        this.open = open;
    }

    /** Situations first, in the game's order, then the biomes by the name the player reads. */
    private static List<PlaceMusic> sorted(List<PlaceMusic> places) {
        Collator byName = Collator.getInstance();
        Comparator<PlaceMusic> order = (first, second) -> {
            boolean firstIsSituation = first.place() instanceof Place.Situation;
            if (firstIsSituation != second.place() instanceof Place.Situation) {
                return firstIsSituation ? -1 : 1;
            }
            return firstIsSituation
                    ? Place.ORDER.compare(first.place(), second.place())
                    : byName.compare(
                            PlaceNames.of(first.place()).getString(),
                            PlaceNames.of(second.place()).getString());
        };
        return places.stream().sorted(order).toList();
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int top = getY();
        if (!inWorld) {
            graphics.text(
                    font,
                    Paint.fit(
                            font,
                            Component.translatable("spoticraft.player.game_music.no_world")
                                    .getString(),
                            width),
                    getX(),
                    top + 2,
                    Theme.TEXT_MUTED,
                    false);
            top += NOTE;
        }
        drawHeader(graphics, top);
        Box content = contentBox();
        scroll = Math.clamp(scroll, 0, Math.max(0, places.size() * ROW - content.height()));
        graphics.enableScissor(content.x(), content.y(), content.right(), content.bottom());
        int y = content.y() - (int) scroll;
        LibraryState current = state.get();
        PlaceMusic pointed = null;
        for (PlaceMusic music : places) {
            Box row = new Box(content.x(), y, content.width(), ROW);
            if (content.contains(mouseX, mouseY) && row.contains(mouseX, mouseY)) {
                graphics.fill(row.x(), row.y(), row.right(), row.bottom(), Theme.HOVER);
                pointed = music;
            }
            drawPlace(graphics, music, row, current);
            y += ROW;
        }
        graphics.disableScissor();
        if (pointed != null && !pointed.biomes().isEmpty()) {
            graphics.setTooltipForNextFrame(font, font.split(biomeNames(pointed), TOOLTIP_WIDTH), mouseX, mouseY);
        }
    }

    /** The names of the columns. */
    private void drawHeader(GuiGraphicsExtractor graphics, int y) {
        Box row = new Box(getX(), y, width, ROW);
        int textY = row.y() + (row.height() - font.lineHeight) / 2 + 1;
        graphics.text(font, header("place"), row.x() + 4, textY, Theme.TEXT_FAINT, false);
        graphics.text(font, header("tracks"), tracksX(row), textY, Theme.TEXT_FAINT, false);
        graphics.text(font, header("silence"), silenceX(row), textY, Theme.TEXT_FAINT, false);
        graphics.text(font, header("biomes"), biomesX(row), textY, Theme.TEXT_FAINT, false);
        graphics.horizontalLine(row.x(), row.right() - 1, row.bottom() - 1, Theme.DIVIDER);
    }

    private void drawPlace(GuiGraphicsExtractor graphics, PlaceMusic music, Box row, LibraryState current) {
        int textY = row.y() + (row.height() - font.lineHeight) / 2 + 1;
        String name = PlaceNames.of(music.place()).getString();
        graphics.text(font, Paint.fit(font, name, tracksX(row) - row.x() - 10), row.x() + 4, textY, Theme.TEXT, false);
        int tracks = new TrackCollection.OfPlace(music.place()).tracks(current).size();
        graphics.text(
                font,
                Component.translatable(tracks == 1 ? "spoticraft.player.track" : "spoticraft.player.tracks", tracks),
                tracksX(row),
                textY,
                Theme.TEXT_MUTED,
                false);
        graphics.text(
                font,
                SilenceText.of(music.minDelay(), music.maxDelay()),
                silenceX(row),
                textY,
                Theme.TEXT_MUTED,
                false);
        int biomes = music.biomes().size();
        if (biomes > 0) {
            graphics.text(
                    font,
                    Component.translatable(
                            biomes == 1 ? "spoticraft.player.game_music.biome" : "spoticraft.player.game_music.biomes",
                            biomes),
                    biomesX(row),
                    textY,
                    Theme.TEXT_MUTED,
                    false);
        }
    }

    /** The biomes that play a place's music, by the names the game gives them. */
    private static Component biomeNames(PlaceMusic music) {
        Collator byName = Collator.getInstance();
        List<String> names = music.biomes().stream()
                .map(biome -> PlaceNames.of(new Place.Biome(biome)).getString())
                .sorted(byName)
                .toList();
        return Component.literal(String.join(", ", names));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!isMouseOver(mouseX, mouseY)) {
            return false;
        }
        scroll -= scrollY * SCROLL_STEP;
        return true;
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        PlaceMusic music = placeAt(event.x(), event.y());
        if (music != null) {
            open.accept(music.place());
        }
    }

    /** The place under a point of the screen, if any. */
    private @Nullable PlaceMusic placeAt(double x, double y) {
        Box content = contentBox();
        if (!content.contains(x, y)) {
            return null;
        }
        int place = (int) Math.floor((y - content.y() + scroll) / ROW);
        return place >= 0 && place < places.size() ? places.get(place) : null;
    }

    private Box contentBox() {
        int top = getY() + (inWorld ? 0 : NOTE) + ROW + 2;
        return new Box(getX(), top, width, Math.max(0, getY() + height - top));
    }

    private int biomesX(Box row) {
        return row.right() - BIOMES_WIDTH;
    }

    private int silenceX(Box row) {
        return biomesX(row) - SILENCE_WIDTH;
    }

    private int tracksX(Box row) {
        return silenceX(row) - TRACKS_WIDTH;
    }

    private static Component header(String column) {
        return Component.translatable("spoticraft.player.game_music.column." + column);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
    }
}
