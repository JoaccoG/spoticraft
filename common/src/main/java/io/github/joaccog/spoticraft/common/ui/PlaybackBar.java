package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.core.catalog.Album;
import io.github.joaccog.spoticraft.core.catalog.AlbumGroup;
import io.github.joaccog.spoticraft.core.catalog.Composer;
import io.github.joaccog.spoticraft.core.catalog.Track;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * The playback bar along the bottom of the player: the playing track on the left, the controls in the middle and the
 * queue and volume on the right. The main button plays and stops today. The other controls stay in place, disabled,
 * until the player can pause, seek, follow a queue, shuffle and repeat.
 */
final class PlaybackBar {
    private static final int BUTTON = 14;
    private static final int MAIN = 18;
    private static final int GAP = 4;
    private static final int COVER = 24;
    private static final int PROGRESS_WIDTH = 220;
    /** The progress bar's times, until the player knows a track's position and length. */
    private static final String TIME = "-:--";

    private final Box box;
    private final Font font;
    private final Supplier<LibraryState> state;
    private final Consumer<LibraryIntent> dispatch;
    private final IconButton main;
    private final List<IconButton> buttons;
    private final Box progress;
    private final int infoWidth;

    PlaybackBar(Box box, Font font, Supplier<LibraryState> state, Consumer<LibraryIntent> dispatch) {
        this.box = box;
        this.font = font;
        this.state = state;
        this.dispatch = dispatch;
        int progressWidth = Math.min(PROGRESS_WIDTH, box.width() / 4);
        this.progress = new Box(box.x() + (box.width() - progressWidth) / 2, box.y() + MAIN + 9, progressWidth, 2);
        // The track's text ends where the progress bar's left time label begins, with room for the like button.
        int textX = box.x() + 8 + COVER + 8;
        int infoRight = progress.x() - 6 - font.width(TIME) - 6;
        this.infoWidth = Math.max(24, infoRight - textX - BUTTON - 4);
        this.main = IconButton.primary(MAIN, Icon.PLAY, label("play"), this::pressMain);
        List<IconButton> controls = List.of(
                IconButton.soon(BUTTON, Icon.SHUFFLE, label("shuffle")),
                IconButton.soon(BUTTON, Icon.PREVIOUS, label("previous")),
                main,
                IconButton.soon(BUTTON, Icon.NEXT, label("next")),
                IconButton.soon(BUTTON, Icon.REPEAT, label("repeat")));
        int controlsWidth = controls.stream().mapToInt(AbstractWidget::getWidth).sum() + GAP * (controls.size() - 1);
        int x = box.x() + (box.width() - controlsWidth) / 2;
        for (IconButton control : controls) {
            control.setPosition(x, box.y() + 4 + (MAIN - control.getHeight()) / 2);
            x += control.getWidth() + GAP;
        }
        IconButton volume = IconButton.soon(BUTTON, Icon.VOLUME, label("volume"));
        IconButton queue = IconButton.soon(BUTTON, Icon.QUEUE, label("queue"));
        IconButton like = IconButton.soon(BUTTON, Icon.HEART, label("like"));
        int middle = box.y() + (box.height() - BUTTON) / 2;
        volume.setPosition(box.right() - 8 - BUTTON, middle);
        queue.setPosition(volume.getX() - GAP - BUTTON, middle);
        like.setPosition(textX + infoWidth + 2, middle);
        this.buttons =
                List.of(controls.get(0), controls.get(1), main, controls.get(3), controls.get(4), queue, volume, like);
    }

    List<IconButton> widgets() {
        return buttons;
    }

    /** Shows the main button as play or stop. Call it before the buttons draw. */
    void update() {
        boolean playing = state.get().nowPlaying() != null;
        main.show(playing ? Icon.STOP : Icon.PLAY, label(playing ? "stop" : "play"));
    }

    /** Draws the playing track and the progress bar. */
    void draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        drawNowPlaying(graphics, state.get().nowPlaying());
        drawProgress(graphics, mouseX, mouseY);
    }

    private void drawNowPlaying(GuiGraphicsExtractor graphics, @Nullable Track playing) {
        int coverX = box.x() + 8;
        int coverY = box.y() + (box.height() - COVER) / 2;
        graphics.fill(
                coverX,
                coverY,
                coverX + COVER,
                coverY + COVER,
                Theme.withAlpha(Theme.ACCENT, playing == null ? 0x20 : 0x40));
        graphics.outline(coverX, coverY, COVER, COVER, Theme.BORDER);
        Icon.NOTE.drawCentered(
                graphics, coverX, coverY, COVER, COVER, playing == null ? Theme.TEXT_FAINT : Theme.ACCENT);
        int textX = coverX + COVER + 8;
        int width = infoWidth;
        String title = playing == null ? label("idle").getString() : playing.title();
        String detail = playing == null ? label("idle.hint").getString() : detail(playing);
        graphics.text(
                font,
                Paint.fit(font, title, width),
                textX,
                coverY + 3,
                playing == null ? Theme.TEXT_MUTED : Theme.TEXT,
                false);
        graphics.text(font, Paint.fit(font, detail, width), textX, coverY + 14, Theme.TEXT_FAINT, false);
    }

    private void drawProgress(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        Box bar = progress;
        graphics.text(font, TIME, bar.x() - 6 - font.width(TIME), bar.y() - 3, Theme.TEXT_FAINT, false);
        graphics.text(font, TIME, bar.right() + 6, bar.y() - 3, Theme.TEXT_FAINT, false);
        graphics.fill(bar.x(), bar.y(), bar.right(), bar.bottom(), Theme.DIVIDER);
        Box hover = new Box(bar.x(), bar.y() - 3, bar.width(), bar.height() + 6);
        if (hover.contains(mouseX, mouseY)) {
            graphics.setTooltipForNextFrame(
                    font, Component.translatable("spoticraft.player.soon", label("seek")), mouseX, mouseY);
        }
    }

    private void pressMain() {
        LibraryState current = state.get();
        if (current.nowPlaying() != null) {
            dispatch.accept(new LibraryIntent.Stop());
            return;
        }
        current.albums().stream()
                .map(AlbumGroup::tracks)
                .flatMap(List::stream)
                .findFirst()
                .ifPresent(track -> dispatch.accept(new LibraryIntent.PlayTrack(track.id(), List.of(track.id()))));
    }

    private static String detail(Track track) {
        String composers = track.composers().stream().map(Composer::name).collect(Collectors.joining(", "));
        Album album = track.album();
        if (album == null) {
            return composers;
        }
        return composers.isEmpty() ? album.title() : composers + " · " + album.title();
    }

    private static Component label(String control) {
        return Component.translatable("spoticraft.player.control." + control);
    }
}
