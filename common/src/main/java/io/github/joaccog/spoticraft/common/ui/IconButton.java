package io.github.joaccog.spoticraft.common.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * A square button that shows one {@link Icon}. Its label is its tooltip and what the narrator reads. A button for a
 * feature that is not there yet stays visible and disabled, and says so in its tooltip.
 */
final class IconButton extends AbstractWidget {
    private final Runnable onPress;
    private final boolean primary;
    private Icon icon;
    private boolean toggled;

    private IconButton(int size, Icon icon, Component label, Runnable onPress, boolean primary) {
        super(0, 0, size, size, label);
        this.icon = icon;
        this.onPress = onPress;
        this.primary = primary;
        setTooltip(Tooltip.create(label));
    }

    /** A plain button: the icon alone, lit on hover. */
    static IconButton plain(int size, Icon icon, Component label, Runnable onPress) {
        return new IconButton(size, icon, label, onPress, false);
    }

    /** The main button of a group: a light square with a dark icon. */
    static IconButton primary(int size, Icon icon, Component label, Runnable onPress) {
        return new IconButton(size, icon, label, onPress, true);
    }

    /** A button for a feature that is not there yet. */
    static IconButton soon(int size, Icon icon, Component label) {
        IconButton button = new IconButton(size, icon, label, () -> {}, false);
        button.active = false;
        button.setTooltip(Tooltip.create(Component.translatable("spoticraft.player.soon", label)));
        return button;
    }

    /** Changes the icon and the label. Showing what it already shows changes nothing. */
    void show(Icon icon, Component label) {
        if (icon == this.icon && label.equals(getMessage())) {
            return;
        }
        this.icon = icon;
        setMessage(label);
        setTooltip(Tooltip.create(label));
    }

    void setToggled(boolean toggled) {
        this.toggled = toggled;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        if (primary) {
            graphics.fill(x, y, x + width, y + height, isHoveredOrFocused() ? Theme.ACCENT : Theme.LIGHT);
            icon.drawCentered(graphics, x, y, width, height, Theme.ON_LIGHT);
            return;
        }
        if (active && isHoveredOrFocused()) {
            graphics.fill(x, y, x + width, y + height, Theme.HOVER);
        }
        icon.drawCentered(graphics, x, y, width, height, color());
    }

    private int color() {
        if (!active) {
            return Theme.withAlpha(Theme.TEXT_FAINT, 0x80);
        }
        if (toggled) {
            return Theme.ACCENT;
        }
        return isHoveredOrFocused() ? Theme.TEXT : Theme.TEXT_MUTED;
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        onPress.run();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
