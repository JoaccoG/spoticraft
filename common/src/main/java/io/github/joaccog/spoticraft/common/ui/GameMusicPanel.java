package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.common.PlaceMusic;
import io.github.joaccog.spoticraft.core.catalog.Place;
import io.github.joaccog.spoticraft.core.context.PlaceAdjustment;
import io.github.joaccog.spoticraft.core.context.PlaylistUse;
import java.text.Collator;
import java.util.ArrayList;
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
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/**
 * Where vanilla Minecraft plays its music: each situation and biome with music, how many tracks it plays, the silence
 * between them and the biomes that play it. A place the listener changed is tagged. Pointing at a place says what
 * the listener changed there and lists its biomes. Clicking it opens its tracks. The
 * list scrolls when it does not fit.
 */
final class GameMusicPanel extends AbstractWidget {
    private static final int ROW = 14;
    private static final int NOTE = 14;
    /** The room between two columns. */
    private static final int GAP = 10;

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
        LibraryState current = state.get();
        Columns columns = columns(current);
        drawHeader(graphics, top, columns);
        Box content = contentBox();
        scroll = Math.clamp(scroll, 0, Math.max(0, places.size() * ROW - content.height()));
        graphics.enableScissor(content.x(), content.y(), content.right(), content.bottom());
        int y = content.y() - (int) scroll;
        PlaceMusic pointed = null;
        for (PlaceMusic music : places) {
            Box row = new Box(content.x(), y, content.width(), ROW);
            if (content.contains(mouseX, mouseY) && row.contains(mouseX, mouseY)) {
                graphics.fill(row.x(), row.y(), row.right(), row.bottom(), Theme.HOVER);
                pointed = music;
            }
            drawPlace(graphics, music, row, current, columns);
            y += ROW;
        }
        graphics.disableScissor();
        if (pointed != null) {
            List<FormattedCharSequence> lines = tooltip(pointed, current);
            if (!lines.isEmpty()) {
                graphics.setTooltipForNextFrame(font, lines, mouseX, mouseY);
            }
        }
    }

    /** The names of the columns. */
    private void drawHeader(GuiGraphicsExtractor graphics, int y, Columns columns) {
        Box row = new Box(getX(), y, width, ROW);
        int textY = row.y() + (row.height() - font.lineHeight) / 2 + 1;
        graphics.text(
                font,
                Paint.fit(font, header("place").getString(), columns.tracks() - row.x() - GAP),
                row.x() + 4,
                textY,
                Theme.TEXT_FAINT,
                false);
        graphics.text(font, header("tracks"), columns.tracks(), textY, Theme.TEXT_FAINT, false);
        graphics.text(font, header("silence"), columns.silence(), textY, Theme.TEXT_FAINT, false);
        if (columns.showsBiomes()) {
            graphics.text(font, header("biomes"), columns.biomes(), textY, Theme.TEXT_FAINT, false);
        }
        graphics.horizontalLine(row.x(), row.right() - 1, row.bottom() - 1, Theme.DIVIDER);
    }

    private void drawPlace(
            GuiGraphicsExtractor graphics, PlaceMusic music, Box row, LibraryState current, Columns columns) {
        int textY = row.y() + (row.height() - font.lineHeight) / 2 + 1;
        String name = PlaceNames.of(music.place()).getString();
        int nameWidth = columns.tracks() - row.x() - GAP;
        if (current.adjustment(music.place()).adjusts()) {
            String tag = Component.translatable("spoticraft.player.game_music.adjusted")
                    .getString();
            int tagWidth = font.width(tag) + 4;
            String shown = Paint.fit(font, name, nameWidth - tagWidth - 4);
            graphics.text(font, shown, row.x() + 4, textY, Theme.TEXT, false);
            Paint.chip(graphics, font, tag, row.x() + 4 + font.width(shown) + 4, row.y() + 1, Theme.ACCENT);
        } else {
            graphics.text(font, Paint.fit(font, name, nameWidth), row.x() + 4, textY, Theme.TEXT, false);
        }
        graphics.text(font, tracksText(music, current), columns.tracks(), textY, Theme.TEXT_MUTED, false);
        graphics.text(font, silenceText(music), columns.silence(), textY, Theme.TEXT_MUTED, false);
        Component biomes = biomesText(music);
        if (columns.showsBiomes() && biomes != null) {
            graphics.text(font, biomes, columns.biomes(), textY, Theme.TEXT_MUTED, false);
        }
    }

    /**
     * Where the columns start, each as wide as what it shows. The place's name takes the room left. When that room is
     * too small the count of biomes makes way, as the pointer still lists them.
     */
    private Columns columns(LibraryState current) {
        int right = getX() + width - 4;
        int tracks = font.width(header("tracks"));
        int silence = font.width(header("silence"));
        int biomes = font.width(header("biomes"));
        for (PlaceMusic music : places) {
            tracks = Math.max(tracks, font.width(tracksText(music, current)));
            silence = Math.max(silence, font.width(silenceText(music)));
            Component count = biomesText(music);
            biomes = count == null ? biomes : Math.max(biomes, font.width(count));
        }
        int biomesX = right - biomes;
        int silenceX = biomesX - GAP - silence;
        int tracksX = silenceX - GAP - tracks;
        if (tracksX - getX() < width / 3) {
            silenceX = right - silence;
            return new Columns(silenceX - GAP - tracks, silenceX, -1);
        }
        return new Columns(tracksX, silenceX, biomesX);
    }

    private static Component tracksText(PlaceMusic music, LibraryState current) {
        int tracks = new TrackCollection.OfPlace(music.place()).plays(current).size();
        return Component.translatable(tracks == 1 ? "spoticraft.player.track" : "spoticraft.player.tracks", tracks);
    }

    private static Component silenceText(PlaceMusic music) {
        return SilenceText.of(music.minDelay(), music.maxDelay());
    }

    /** How many biomes play a place's music, or null when it belongs to none. */
    private static @Nullable Component biomesText(PlaceMusic music) {
        int biomes = music.biomes().size();
        if (biomes == 0) {
            return null;
        }
        return Component.translatable(
                biomes == 1 ? "spoticraft.player.game_music.biome" : "spoticraft.player.game_music.biomes", biomes);
    }

    /** What the listener changed in a place, then the biomes that play its music. */
    private List<FormattedCharSequence> tooltip(PlaceMusic music, LibraryState current) {
        List<FormattedCharSequence> lines = new ArrayList<>();
        PlaceAdjustment adjustment = current.adjustment(music.place());
        String playlistId = adjustment.playlistId();
        if (playlistId != null) {
            current.playlist(playlistId)
                    .ifPresent(playlist -> lines.add(Component.translatable(
                                    adjustment.use() == PlaylistUse.ONLY
                                            ? "spoticraft.player.game_music.only"
                                            : "spoticraft.player.game_music.adds",
                                    playlist.name())
                            .getVisualOrderText()));
        }
        int leftOut = adjustment.leftOut().size();
        if (leftOut > 0) {
            lines.add(Component.translatable(
                            leftOut == 1
                                    ? "spoticraft.player.game_music.left_out.one"
                                    : "spoticraft.player.game_music.left_out",
                            leftOut)
                    .getVisualOrderText());
        }
        if (!music.biomes().isEmpty()) {
            lines.addAll(font.split(biomeNames(music), TOOLTIP_WIDTH));
        }
        return lines;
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

    private static Component header(String column) {
        return Component.translatable("spoticraft.player.game_music.column." + column);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
    }

    /**
     * Where each column's text starts.
     *
     * @param biomes where the count of biomes starts, or -1 when it makes way
     */
    private record Columns(int tracks, int silence, int biomes) {
        boolean showsBiomes() {
            return biomes >= 0;
        }
    }
}
