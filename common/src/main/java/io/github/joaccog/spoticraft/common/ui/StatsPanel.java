package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.core.insights.ListeningStats;
import io.github.joaccog.spoticraft.core.insights.ListeningStats.Ranked;
import io.github.joaccog.spoticraft.core.insights.StatsPeriod;
import java.util.List;
import java.util.Locale;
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
 * The listening statistics of the period the listener picks: how long they listened, how many times a track started,
 * and the tracks, albums and composers they listened to the longest. Clicking a top track plays the top tracks from
 * it. The content scrolls when it does not fit.
 */
final class StatsPanel extends AbstractWidget {
    private static final int CHIP_HEIGHT = 14;
    private static final int ROW = 14;
    private static final int SECTION_GAP = 10;
    private static final int RANK = 16;
    private static final int SCROLL_STEP = ROW * 3;

    private final Font font;
    private final Supplier<LibraryState> state;
    private final Consumer<LibraryIntent> dispatch;
    private double scroll;

    StatsPanel(Box box, Font font, Supplier<LibraryState> state, Consumer<LibraryIntent> dispatch) {
        super(box.x(), box.y(), box.width(), box.height(), Component.translatable("spoticraft.player.stats"));
        this.font = font;
        this.state = state;
        this.dispatch = dispatch;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        LibraryState current = state.get();
        drawPeriods(graphics, current.statsPeriod(), mouseX, mouseY);
        Box content = contentBox();
        ListeningStats stats = current.stats();
        if (stats.period() != current.statsPeriod()) {
            return;
        }
        if (stats.listens() == 0) {
            graphics.text(
                    font,
                    Paint.fit(
                            font,
                            Component.translatable("spoticraft.player.stats.empty")
                                    .getString(),
                            width),
                    content.x(),
                    content.y() + 4,
                    Theme.TEXT_MUTED,
                    false);
            return;
        }
        scroll = Math.clamp(scroll, 0, Math.max(0, contentHeight(stats) - content.height()));
        graphics.enableScissor(content.x(), content.y(), content.right(), content.bottom());
        int y = content.y() - (int) scroll;
        Component summary = stats.listens() == 1
                ? Component.translatable("spoticraft.player.stats.summary.one", ListenedTime.of(stats.listened()))
                : Component.translatable(
                        "spoticraft.player.stats.summary", ListenedTime.of(stats.listened()), stats.listens());
        graphics.text(font, summary, content.x(), y + 2, Theme.TEXT, false);
        y += ROW + SECTION_GAP;
        y = drawHeading(graphics, "top_tracks", content.x(), y, content.width());
        for (int place = 0; place < stats.topTracks().size(); place++) {
            Ranked track = stats.topTracks().get(place);
            Box row = new Box(content.x(), y, content.width(), ROW);
            boolean playing = track.id().equals(current.playing());
            if (playing) {
                graphics.fill(row.x(), row.y(), row.right(), row.bottom(), Theme.NOW_FILL);
            } else if (content.contains(mouseX, mouseY) && row.contains(mouseX, mouseY)) {
                graphics.fill(row.x(), row.y(), row.right(), row.bottom(), Theme.HOVER);
            }
            drawRanked(graphics, place, track, row, playing ? Theme.NOW_TEXT : Theme.TEXT);
            y += ROW;
        }
        y += SECTION_GAP;
        int half = (content.width() - SECTION_GAP) / 2;
        drawColumn(graphics, "top_albums", stats.topAlbums(), content.x(), y, half);
        drawColumn(graphics, "top_composers", stats.topComposers(), content.x() + half + SECTION_GAP, y, half);
        graphics.disableScissor();
    }

    /** The periods the listener can pick, as chips, the one picked lit. */
    private void drawPeriods(GuiGraphicsExtractor graphics, StatsPeriod asked, int mouseX, int mouseY) {
        for (StatsPeriod period : StatsPeriod.values()) {
            Box chip = chipBox(period);
            Component label = periodLabel(period);
            boolean on = period == asked;
            if (on) {
                graphics.fill(chip.x(), chip.y(), chip.right(), chip.bottom(), Theme.LIGHT);
            } else {
                graphics.outline(chip.x(), chip.y(), chip.width(), chip.height(), Theme.BORDER);
                if (chip.contains(mouseX, mouseY)) {
                    graphics.fill(chip.x(), chip.y(), chip.right(), chip.bottom(), Theme.HOVER);
                }
            }
            int textY = chip.y() + (chip.height() - font.lineHeight) / 2 + 1;
            graphics.text(font, label, chip.x() + 5, textY, on ? Theme.ON_LIGHT : Theme.TEXT_MUTED, false);
        }
    }

    /** Draws a section's heading and returns where its rows start. */
    private int drawHeading(GuiGraphicsExtractor graphics, String key, int x, int y, int columnWidth) {
        graphics.text(font, Component.translatable("spoticraft.player.stats." + key), x, y, Theme.TEXT_FAINT, false);
        graphics.horizontalLine(x, x + columnWidth - 1, y + font.lineHeight + 1, Theme.DIVIDER);
        return y + font.lineHeight + 4;
    }

    /** Draws a ranked column of albums or composers. */
    private void drawColumn(
            GuiGraphicsExtractor graphics, String key, List<Ranked> ranked, int x, int y, int columnWidth) {
        int rowY = drawHeading(graphics, key, x, y, columnWidth);
        for (int place = 0; place < ranked.size(); place++) {
            drawRanked(graphics, place, ranked.get(place), new Box(x, rowY, columnWidth, ROW), Theme.TEXT);
            rowY += ROW;
        }
    }

    /** One ranked line: its place, its name and how long it was listened to. */
    private void drawRanked(GuiGraphicsExtractor graphics, int place, Ranked ranked, Box row, int color) {
        int textY = row.y() + (row.height() - font.lineHeight) / 2 + 1;
        String rank = String.valueOf(place + 1);
        graphics.text(font, rank, row.x() + RANK - 4 - font.width(rank), textY, Theme.TEXT_FAINT, false);
        Component time = ListenedTime.of(ranked.listened());
        int timeX = row.right() - 4 - font.width(time);
        graphics.text(font, time, timeX, textY, Theme.TEXT_MUTED, false);
        graphics.text(
                font, Paint.fit(font, ranked.name(), timeX - row.x() - RANK - 6), row.x() + RANK, textY, color, false);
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
        for (StatsPeriod period : StatsPeriod.values()) {
            if (chipBox(period).contains(event.x(), event.y())) {
                dispatch.accept(new LibraryIntent.ShowStats(period));
                scroll = 0;
                return;
            }
        }
        LibraryState current = state.get();
        Integer place = topTrackAt(current.stats(), event.x(), event.y());
        if (place != null) {
            List<String> top =
                    current.stats().topTracks().stream().map(Ranked::id).toList();
            dispatch.accept(new LibraryIntent.PlayFrom(top, place));
        }
    }

    /** The place of the top track under a point of the screen, if any. */
    private @Nullable Integer topTrackAt(ListeningStats stats, double x, double y) {
        Box content = contentBox();
        if (!content.contains(x, y) || stats.listens() == 0) {
            return null;
        }
        int first = content.y() - (int) scroll + ROW + SECTION_GAP + font.lineHeight + 4;
        int place = (int) Math.floor((y - first) / ROW);
        return y >= first && place < stats.topTracks().size() ? place : null;
    }

    private int contentHeight(ListeningStats stats) {
        int sectionHeading = font.lineHeight + 4;
        int groups = Math.max(stats.topAlbums().size(), stats.topComposers().size());
        return ROW
                + SECTION_GAP
                + sectionHeading
                + stats.topTracks().size() * ROW
                + SECTION_GAP
                + sectionHeading
                + groups * ROW;
    }

    private Box chipBox(StatsPeriod period) {
        int x = getX();
        for (StatsPeriod before : StatsPeriod.values()) {
            int chipWidth = font.width(periodLabel(before)) + 10;
            if (before == period) {
                return new Box(x, getY(), chipWidth, CHIP_HEIGHT);
            }
            x += chipWidth + 4;
        }
        throw new IllegalStateException();
    }

    private Box contentBox() {
        int top = getY() + CHIP_HEIGHT + 8;
        return new Box(getX(), top, width, Math.max(0, getY() + height - top));
    }

    private static Component periodLabel(StatsPeriod period) {
        return Component.translatable(
                "spoticraft.player.stats.period." + period.name().toLowerCase(Locale.ROOT));
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
    }
}
