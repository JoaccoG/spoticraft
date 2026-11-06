package io.github.joaccog.spoticraft.common.ui;

import io.github.joaccog.spoticraft.core.playback.PlaybackProgress;
import java.time.Duration;
import java.time.Instant;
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
 * The progress bar under the controls, between the time played and the track's length. Clicking it or dragging along
 * it moves the track there once the mouse lets go. It works once the player knows how long the track lasts.
 */
final class SeekBar extends AbstractWidget {
    /** The widest time the bar shows, to lay out the bar around it. */
    static final String WIDEST_TIME = "00:00";

    private static final String NO_TIME = "-:--";
    /** How far above and below the thin bar the mouse still reaches it. */
    private static final int REACH = 3;

    private final Box bar;
    private final Font font;
    private final Supplier<LibraryState> state;
    private final Consumer<LibraryIntent> dispatch;

    /** Where along the bar the mouse holds it, from 0 to 1, or null while it is not held. */
    private @Nullable Double held;

    SeekBar(Box bar, Font font, Supplier<LibraryState> state, Consumer<LibraryIntent> dispatch) {
        super(
                bar.x(),
                bar.y() - REACH,
                bar.width(),
                bar.height() + 2 * REACH,
                Component.translatable("spoticraft.player.control.seek"));
        this.bar = bar;
        this.font = font;
        this.state = state;
        this.dispatch = dispatch;
    }

    /** A time as the bar shows it: minutes and seconds, with hours in front once there are any. */
    static String time(Duration duration) {
        long seconds = Math.max(duration.toSeconds(), 0);
        long hours = seconds / 3600;
        long minutes = seconds / 60 % 60;
        return hours > 0
                ? "%d:%02d:%02d".formatted(hours, minutes, seconds % 60)
                : "%d:%02d".formatted(minutes, seconds % 60);
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        PlaybackProgress progress = state.get().progress();
        Duration length = progress == null ? null : progress.length();
        active = length != null && !length.isZero();
        Double grabbed = held;
        Duration shown = null;
        if (progress != null) {
            shown = grabbed != null && length != null ? along(length, grabbed) : progress.positionAt(Instant.now());
        }
        String played = shown == null ? NO_TIME : time(shown);
        String total = length == null ? NO_TIME : time(length);
        int textY = bar.y() - 3;
        graphics.text(font, played, bar.x() - 6 - font.width(played), textY, Theme.TEXT_FAINT, false);
        graphics.text(font, total, bar.right() + 6, textY, Theme.TEXT_FAINT, false);
        graphics.fill(bar.x(), bar.y(), bar.right(), bar.bottom(), Theme.DIVIDER);
        if (!active || length == null || shown == null) {
            return;
        }
        double fraction = Math.clamp((double) shown.toMillis() / length.toMillis(), 0, 1);
        int filled = bar.x() + (int) Math.round(bar.width() * fraction);
        boolean lit = grabbed != null || isHovered();
        graphics.fill(bar.x(), bar.y(), filled, bar.bottom(), lit ? Theme.ACCENT : Theme.LIGHT);
        if (lit) {
            graphics.fill(filled - 2, bar.y() - 2, filled + 2, bar.bottom() + 2, Theme.LIGHT);
        }
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        held = fraction(event.x());
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dx, double dy) {
        held = fraction(event.x());
    }

    @Override
    public void onRelease(MouseButtonEvent event) {
        Double grabbed = held;
        held = null;
        PlaybackProgress progress = state.get().progress();
        Duration length = progress == null ? null : progress.length();
        if (grabbed != null && length != null) {
            dispatch.accept(new LibraryIntent.Seek(along(length, grabbed)));
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
    }

    private double fraction(double mouseX) {
        return Math.clamp((mouseX - bar.x()) / bar.width(), 0, 1);
    }

    private static Duration along(Duration length, double fraction) {
        return Duration.ofMillis(Math.round(length.toMillis() * fraction));
    }
}
