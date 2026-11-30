package io.github.joaccog.spoticraft.common.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * The settings page: each setting with what it does below its name and its control at the right. The content scrolls
 * when it does not fit.
 */
final class SettingsPanel extends AbstractWidget {
    private static final int SECTION = 18;
    private static final int ROW = 26;
    private static final int SWITCH_WIDTH = 20;
    private static final int SWITCH_HEIGHT = 10;
    private static final int CHIP_HEIGHT = 14;
    private static final int SCROLL_STEP = ROW * 2;

    private final Font font;
    private final Supplier<List<SettingRow>> rows;
    private double scroll;

    SettingsPanel(Box box, Font font, Supplier<List<SettingRow>> rows) {
        super(box.x(), box.y(), box.width(), box.height(), Component.translatable("spoticraft.player.settings"));
        this.font = font;
        this.rows = rows;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        List<SettingRow> shown = rows.get();
        scroll = Math.clamp(scroll, 0, Math.max(0, contentHeight(shown) - height));
        graphics.enableScissor(getX(), getY(), getRight(), getBottom());
        int y = getY() - (int) scroll;
        boolean inside = isMouseOver(mouseX, mouseY);
        for (SettingRow row : shown) {
            Box box = new Box(getX(), y, width, height(row));
            draw(graphics, row, box, inside ? mouseX : -1, inside ? mouseY : -1);
            y = box.bottom();
        }
        graphics.disableScissor();
    }

    private void draw(GuiGraphicsExtractor graphics, SettingRow row, Box box, int mouseX, int mouseY) {
        switch (row) {
            case SettingRow.Section section ->
                graphics.text(
                        font, section.title(), box.x(), box.bottom() - font.lineHeight - 2, Theme.TEXT_FAINT, false);
            case SettingRow.Toggle toggle -> {
                if (box.contains(mouseX, mouseY)) {
                    graphics.fill(box.x(), box.y(), box.right(), box.bottom(), Theme.HOVER);
                }
                Box control = switchBox(box);
                drawText(graphics, toggle.label(), toggle.description(), box, control.x());
                boolean on = toggle.on().getAsBoolean();
                if (on) {
                    graphics.fill(control.x(), control.y(), control.right(), control.bottom(), Theme.ACCENT);
                } else {
                    graphics.outline(control.x(), control.y(), control.width(), control.height(), Theme.BORDER);
                }
                int knob = on ? control.right() - SWITCH_HEIGHT : control.x();
                graphics.fill(knob + 2, control.y() + 2, knob + SWITCH_HEIGHT - 2, control.bottom() - 2, Theme.TEXT);
            }
            case SettingRow.Choice choice -> {
                List<Box> chips = chipBoxes(choice, box);
                drawText(
                        graphics,
                        choice.label(),
                        choice.description(),
                        box,
                        chips.getFirst().x());
                int picked = choice.picked().getAsInt();
                for (int option = 0; option < chips.size(); option++) {
                    Box chip = chips.get(option);
                    boolean on = option == picked;
                    if (on) {
                        graphics.fill(chip.x(), chip.y(), chip.right(), chip.bottom(), Theme.LIGHT);
                    } else {
                        graphics.outline(chip.x(), chip.y(), chip.width(), chip.height(), Theme.BORDER);
                        if (chip.contains(mouseX, mouseY)) {
                            graphics.fill(chip.x(), chip.y(), chip.right(), chip.bottom(), Theme.HOVER);
                        }
                    }
                    graphics.text(
                            font,
                            choice.options().get(option),
                            chip.x() + 5,
                            chip.y() + (chip.height() - font.lineHeight) / 2 + 1,
                            on ? Theme.ON_LIGHT : Theme.TEXT_MUTED,
                            false);
                }
            }
            case SettingRow.Action action -> {
                Box button = buttonBox(action, box);
                drawText(graphics, action.label(), action.description().get(), box, button.x());
                boolean hovered = button.contains(mouseX, mouseY);
                graphics.fill(
                        button.x(),
                        button.y(),
                        button.right(),
                        button.bottom(),
                        hovered ? Theme.SELECTED : Theme.HOVER);
                graphics.outline(button.x(), button.y(), button.width(), button.height(), Theme.BORDER);
                graphics.text(
                        font,
                        action.button(),
                        button.x() + 6,
                        button.y() + (button.height() - font.lineHeight) / 2 + 1,
                        Theme.TEXT,
                        false);
            }
        }
    }

    /** The name of a setting and, below it, what it does, both cut short before its control. */
    private void drawText(GuiGraphicsExtractor graphics, Component label, Component description, Box box, int control) {
        int textWidth = control - box.x() - 8;
        graphics.text(font, Paint.fit(font, label.getString(), textWidth), box.x() + 2, box.y() + 4, Theme.TEXT, false);
        graphics.text(
                font,
                Paint.fit(font, description.getString(), textWidth),
                box.x() + 2,
                box.y() + 15,
                Theme.TEXT_FAINT,
                false);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        int y = getY() - (int) scroll;
        for (SettingRow row : rows.get()) {
            Box box = new Box(getX(), y, width, height(row));
            y = box.bottom();
            if (!box.contains(event.x(), event.y())) {
                continue;
            }
            switch (row) {
                case SettingRow.Section section -> {}
                case SettingRow.Toggle toggle -> toggle.flip().run();
                case SettingRow.Choice choice -> {
                    List<Box> chips = chipBoxes(choice, box);
                    for (int option = 0; option < chips.size(); option++) {
                        if (chips.get(option).contains(event.x(), event.y())) {
                            choice.pick().accept(option);
                        }
                    }
                }
                case SettingRow.Action action -> {
                    if (buttonBox(action, box).contains(event.x(), event.y())) {
                        action.press().run();
                    }
                }
            }
            return;
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!isMouseOver(mouseX, mouseY)) {
            return false;
        }
        scroll -= scrollY * SCROLL_STEP;
        return true;
    }

    private Box switchBox(Box row) {
        return new Box(
                row.right() - SWITCH_WIDTH - 4,
                row.y() + (row.height() - SWITCH_HEIGHT) / 2,
                SWITCH_WIDTH,
                SWITCH_HEIGHT);
    }

    private Box buttonBox(SettingRow.Action action, Box row) {
        int buttonWidth = font.width(action.button()) + 12;
        return new Box(row.right() - buttonWidth - 4, row.y() + (row.height() - 16) / 2, buttonWidth, 16);
    }

    /** The chips of a choice, from left to right, ending at the right of its row. */
    private List<Box> chipBoxes(SettingRow.Choice choice, Box row) {
        int total = choice.options().stream()
                        .mapToInt(option -> font.width(option) + 10)
                        .sum()
                + 4 * (choice.options().size() - 1);
        int x = row.right() - total - 4;
        int y = row.y() + (row.height() - CHIP_HEIGHT) / 2;
        List<Box> chips = new ArrayList<>();
        for (Component option : choice.options()) {
            Box chip = new Box(x, y, font.width(option) + 10, CHIP_HEIGHT);
            chips.add(chip);
            x = chip.right() + 4;
        }
        return chips;
    }

    private static int height(SettingRow row) {
        return row instanceof SettingRow.Section ? SECTION : ROW;
    }

    private static int contentHeight(List<SettingRow> rows) {
        return rows.stream().mapToInt(SettingsPanel::height).sum();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage());
    }
}
