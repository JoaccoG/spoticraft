package io.github.joaccog.spoticraft.common.ui;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;

/** One line of the settings page: a section's title or a setting with the control that changes it. */
sealed interface SettingRow {
    /** The title of a group of settings. */
    record Section(Component title) implements SettingRow {}

    /** A setting that is on or off. Clicking its row turns it the other way. */
    record Toggle(Component label, Component description, BooleanSupplier on, Runnable flip) implements SettingRow {}

    /**
     * A setting that takes one of a few values, each shown as a chip.
     *
     * @param picked the place of the value it has now
     * @param pick takes the place of the value the player clicks
     */
    record Choice(Component label, Component description, List<Component> options, IntSupplier picked, IntConsumer pick)
            implements SettingRow {
        public Choice {
            options = List.copyOf(options);
        }
    }

    /** Something the player can do, behind a button. */
    record Action(Component label, Supplier<Component> description, Component button, Runnable press)
            implements SettingRow {}
}
