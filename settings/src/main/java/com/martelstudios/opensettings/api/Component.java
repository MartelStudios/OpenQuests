package com.martelstudios.opensettings.api;

import com.hypixel.hytale.server.core.universe.PlayerRef;

import javax.annotation.Nonnull;
import java.util.function.Consumer;

/**
 * One element of a settings page. The set is closed: a theme styles each kind with one document,
 * so adding a kind is a new theme key and removing one breaks themes.
 */
public sealed interface Component permits Component.Title, Component.Help, Component.Toggle, Component.Dropdown, Component.Slider, Component.Text, Component.Button {

    /** A section heading. */
    record Title(@Nonnull String key) implements Component {}

    /** A line of explanation under a heading or a setting. */
    record Help(@Nonnull String key) implements Component {}

    /** On or off. */
    record Toggle(@Nonnull Setting<Boolean> setting) implements Component {}

    /** One choice among {@code options}. */
    record Dropdown<T>(@Nonnull Setting<T> setting, @Nonnull Options<T> options) implements Component {}

    /** A whole number between {@code min} and {@code max}, moving by {@code step}. */
    record Slider(@Nonnull Setting<Integer> setting, int min, int max, int step) implements Component {

        public Slider {
            if (min > max) throw new IllegalArgumentException("Slider " + setting + " has min " + min + " above max " + max);
            if (step <= 0) throw new IllegalArgumentException("Slider " + setting + " has step " + step);
        }

        /**
         * @return whether {@code value} lies in the range.
         */
        public boolean accepts(int value) {
            return value >= min && value <= max;
        }
    }

    /** Free text. */
    record Text(@Nonnull Setting<String> setting) implements Component {}

    /** Runs {@code action} for the player who pressed it, outside the page's draft. */
    record Button(@Nonnull String labelKey, @Nonnull Consumer<PlayerRef> action) implements Component {}
}
