package com.martelstudios.opensettings.api;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.universe.PlayerRef;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * One element of a settings page. The set is closed: a theme styles each kind with one document,
 * so adding a kind is a new theme key and removing one breaks themes.
 */
public sealed interface Component permits Component.Title, Component.Help, Component.Example, Component.Toggle, Component.Dropdown, Component.Slider, Component.Text, Component.Button, Component.Binding, Component.Entries, Component.Cards {

    /** A section heading. */
    record Title(@Nonnull String key) implements Component {}

    /** A line of explanation under a heading or a setting. */
    record Help(@Nonnull String key) implements Component {}

    /** A short label {@code key}, then {@code sample} shown as is and set apart, such as a format or an example. */
    record Example(@Nonnull String key, @Nonnull String sample) implements Component {}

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

    /**
     * The key of the input action {@code actionId}, shown only: the player rebinds it in the game's own settings.
     *
     * @param hint whether the key's hint shows on screen, a checkbox on the row; {@code null} for a key without one
     */
    record Binding(@Nonnull String actionId, @Nullable Setting<Boolean> hint) implements Component {

        public Binding(@Nonnull String actionId) {
            this(actionId, null);
        }
    }

    /**
     * Pairs a mod keeps itself, from a free key to one of {@code choices}, in priority order: a row
     * adding one, a row each to move up, down or remove, and {@code fallback} closing the list when
     * set. Every change runs at once, outside the page's draft, and the callbacks say whether they took.
     */
    record Entries(@Nonnull Supplier<List<Row>> rows, @Nonnull Options<String> choices,
                   @Nonnull BiPredicate<String, String> add, @Nonnull Predicate<String> remove, @Nonnull BiPredicate<String, Integer> move,
                   @Nullable Setting<String> fallback) implements Component {

        /**
         * One pair, as the list shows it.
         *
         * @param noteKey a remark shown on the row, such as why it never applies; {@code null} for none
         */
        public record Row(@Nonnull String key, @Nonnull String choice, @Nullable String noteKey) {}
    }

    /**
     * Cards with an image, a name and checks, each check giving one setting one value. Every press is
     * stored at once, outside the page's draft, and several checks may share a setting: checking one
     * then unchecks the others, on any card.
     *
     * @param cards what to show a player, read on every draw
     */
    record Cards(@Nonnull Function<UUID, List<Card>> cards) implements Component {

        /**
         * @param image a path under {@code Common/}, {@code null} for none
         * @param all   whether a first check stands for all the others
         */
        public record Card(@Nonnull Message name, @Nullable String image, @Nonnull List<Check<?>> checks, boolean all) {

            public Card {
                checks = List.copyOf(checks);
            }
        }

        /**
         * Checked while {@code setting} holds {@code value}.
         *
         * @param off the value unchecking gives, {@code null} to hand the setting back to its default
         */
        public record Check<T>(@Nonnull Message label, @Nonnull Setting<T> setting, @Nonnull T value, @Nullable T off) {

            /**
             * One value among several. It cannot be unchecked while it is the default.
             */
            @Nonnull
            public static <T> Check<T> of(@Nonnull Message label, @Nonnull Setting<T> setting, @Nonnull T value) {
                return new Check<>(label, setting, value, null);
            }

            /**
             * An on or off setting.
             */
            @Nonnull
            public static Check<Boolean> toggle(@Nonnull Message label, @Nonnull Setting<Boolean> setting) {
                return new Check<>(label, setting, true, false);
            }
        }
    }
}
