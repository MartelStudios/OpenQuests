package com.martelstudios.opensettings.api;

import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Supplier;

/**
 * Player-specific controls whose changes take effect immediately.
 */
@FunctionalInterface
public interface SettingsPanel {

    /**
     * Appends controls to {@code container} for this draw.
     */
    void render(@Nonnull PlayerRef player, @Nonnull UICommandBuilder ui, @Nonnull String container, @Nonnull Buttons buttons);

    /**
     * Binds only controls present on this draw.
     */
    interface Buttons {

        /**
         * Hands {@code action} up to two text fields when {@code selector} is pressed. The page is
         * rebuilt when it returns empty, else the translation key it returns is shown.
         *
         * @param first  the value of the first text field, {@code null} for none
         * @param second the value of the second text field, {@code null} for none
         * @param label  the label showing a refusal, {@code null} for the chat
         */
        void bind(@Nonnull String selector, @Nullable String first, @Nullable String second, @Nullable String label,
                  @Nonnull BiFunction<String, String, Optional<String>> action);

        /**
         * Has the page's Reset run {@code action}. The page is rebuilt when it returns empty, else Reset
         * takes the translation key it returns as its text, such as a question the next press answers.
         * On a draw that does not call this, Reset only clears the values of the page's components.
         */
        void bindReset(@Nonnull Supplier<Optional<String>> action);
    }
}
