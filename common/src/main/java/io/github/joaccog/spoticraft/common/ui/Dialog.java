package io.github.joaccog.spoticraft.common.ui;

import java.util.function.Consumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * A card over the player that asks one thing: a name, or whether to go ahead. Nothing behind it takes clicks or keys
 * until the player answers. Enter picks the main button and Escape the other, as do clicks on them.
 */
final class Dialog {
    private static final int WIDTH = 220;
    private static final int PADDING = 10;
    private static final int BUTTON_HEIGHT = 16;
    private static final int FIELD_HEIGHT = 18;
    private static final int GAP = 8;

    private final Font font;
    private final Component title;
    private final @Nullable Component message;
    private final @Nullable EditBox field;
    private final Component confirm;
    private final Component cancel;
    private final Runnable onConfirm;
    private final Box box;
    /** What the field shows while empty, or nothing. */
    private String hint = "";

    private boolean closed;

    private Dialog(
            Font font,
            Box screen,
            Component title,
            @Nullable Component message,
            @Nullable EditBox field,
            Component confirm,
            Component cancel,
            Runnable onConfirm) {
        this.font = font;
        this.title = title;
        this.message = message;
        this.field = field;
        this.confirm = confirm;
        this.cancel = cancel;
        this.onConfirm = onConfirm;
        int width = Math.min(WIDTH, screen.width() - 2 * PADDING);
        int height = PADDING + font.lineHeight + GAP;
        if (message != null) {
            height += font.wordWrapHeight(message, width - 2 * PADDING) + GAP;
        }
        if (field != null) {
            height += FIELD_HEIGHT + GAP;
        }
        height += BUTTON_HEIGHT + PADDING;
        this.box = new Box(
                screen.x() + (screen.width() - width) / 2, screen.y() + (screen.height() - height) / 2, width, height);
        if (field != null) {
            Box fieldBox = fieldBox();
            field.setRectangle(
                    fieldBox.width() - 8,
                    font.lineHeight,
                    fieldBox.x() + 4,
                    fieldBox.y() + (FIELD_HEIGHT - font.lineHeight) / 2 + 1);
            field.setFocused(true);
        }
    }

    /**
     * Asks for a name.
     *
     * @param value what the field starts with
     * @param hint what the field shows while empty, which is also the name when the player leaves it empty
     * @param named told the name the player confirms
     */
    static Dialog name(
            Font font,
            Box screen,
            Component title,
            Component confirm,
            String value,
            String hint,
            int maxLength,
            Consumer<String> named) {
        EditBox field = new EditBox(font, 0, 0, 0, 0, title);
        field.setBordered(false);
        field.setMaxLength(maxLength);
        field.setValue(value);
        Dialog dialog = new Dialog(
                font,
                screen,
                title,
                null,
                field,
                confirm,
                Component.translatable("spoticraft.player.dialog.cancel"),
                () -> named.accept(field.getValue().isBlank() ? hint : field.getValue()));
        dialog.hint = hint;
        return dialog;
    }

    /** Asks whether to go ahead with something. */
    static Dialog confirm(
            Font font,
            Box screen,
            Component title,
            Component message,
            Component confirm,
            Component cancel,
            Runnable confirmed) {
        return new Dialog(font, screen, title, message, null, confirm, cancel, confirmed);
    }

    /** Whether the player answered. */
    boolean closed() {
        return closed;
    }

    /** Draws the card above everything drawn before it, over a shade that dims the rest. */
    void draw(GuiGraphicsExtractor graphics, Box screen, int mouseX, int mouseY, float partialTick) {
        graphics.nextStratum();
        graphics.fill(screen.x(), screen.y(), screen.right(), screen.bottom(), Theme.BACKDROP);
        Paint.panel(graphics, box.x(), box.y(), box.width(), box.height(), Theme.MENU);
        int x = box.x() + PADDING;
        int y = box.y() + PADDING;
        graphics.text(font, title, x, y, Theme.TEXT, false);
        y += font.lineHeight + GAP;
        if (message != null) {
            graphics.textWithWordWrap(font, message, x, y, box.width() - 2 * PADDING, Theme.TEXT_MUTED, false);
        }
        EditBox shown = field;
        if (shown != null) {
            Box fieldBox = fieldBox();
            Paint.panel(graphics, fieldBox.x(), fieldBox.y(), fieldBox.width(), fieldBox.height(), Theme.FIELD);
            shown.extractRenderState(graphics, mouseX, mouseY, partialTick);
            // The game hides a field's hint while it takes the keys, and this field always does.
            if (shown.getValue().isEmpty() && !hint.isEmpty()) {
                graphics.text(
                        font,
                        Paint.fit(font, hint, fieldBox.width() - 14),
                        shown.getX() + 6,
                        shown.getY(),
                        Theme.TEXT_FAINT,
                        false);
            }
        }
        drawButton(graphics, cancelBox(), cancel, false, mouseX, mouseY);
        drawButton(graphics, confirmBox(), confirm, true, mouseX, mouseY);
    }

    private void drawButton(
            GuiGraphicsExtractor graphics, Box button, Component label, boolean main, int mouseX, int mouseY) {
        boolean hovered = button.contains(mouseX, mouseY);
        if (main) {
            graphics.fill(
                    button.x(), button.y(), button.right(), button.bottom(), hovered ? Theme.ACCENT : Theme.LIGHT);
        } else {
            graphics.outline(button.x(), button.y(), button.width(), button.height(), Theme.BORDER);
            if (hovered) {
                graphics.fill(button.x(), button.y(), button.right(), button.bottom(), Theme.HOVER);
            }
        }
        int textX = button.x() + (button.width() - font.width(label)) / 2;
        int textY = button.y() + (button.height() - font.lineHeight) / 2 + 1;
        graphics.text(font, label, textX, textY, main ? Theme.ON_LIGHT : Theme.TEXT, false);
    }

    /** Takes a click anywhere: its buttons answer, the field takes it, and the rest of the screen ignores it. */
    void mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (confirmBox().contains(event.x(), event.y())) {
            confirm();
        } else if (cancelBox().contains(event.x(), event.y())) {
            closed = true;
        } else if (field != null) {
            field.mouseClicked(event, doubleClick);
        }
    }

    /** Takes every key: Enter confirms, Escape cancels and the field takes the rest. */
    void keyPressed(KeyEvent event) {
        if (event.isConfirmation()) {
            confirm();
        } else if (event.isEscape()) {
            closed = true;
        } else if (field != null) {
            field.keyPressed(event);
        }
    }

    void charTyped(CharacterEvent event) {
        if (field != null) {
            field.charTyped(event);
        }
    }

    private void confirm() {
        closed = true;
        onConfirm.run();
    }

    private Box fieldBox() {
        int y = box.y() + PADDING + font.lineHeight + GAP;
        return new Box(box.x() + PADDING, y, box.width() - 2 * PADDING, FIELD_HEIGHT);
    }

    private Box confirmBox() {
        int width = buttonWidth(confirm);
        return new Box(box.right() - PADDING - width, box.bottom() - PADDING - BUTTON_HEIGHT, width, BUTTON_HEIGHT);
    }

    private Box cancelBox() {
        Box next = confirmBox();
        int width = buttonWidth(cancel);
        return new Box(next.x() - 6 - width, next.y(), width, BUTTON_HEIGHT);
    }

    private int buttonWidth(Component label) {
        return Math.max(50, font.width(label) + 16);
    }
}
