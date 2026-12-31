package com.martelstudios.opensettings.themes;

import com.martelstudios.opensettings.api.Setting;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * What the Themes page shows of one theme.
 *
 * @param image a path under {@code Common/}, {@code null} for none
 * @param boxes the settings it dresses on this server, in the order the theme lists them
 */
public record ThemeCard(@Nonnull String theme, @Nullable String image, @Nonnull List<Box> boxes) {

    /**
     * One setting the theme gives a value to.
     *
     * @param labelKey the translation key naming what it dresses
     * @param checked  whether the setting holds {@code value} right now
     */
    public record Box(@Nonnull Setting<String> setting, @Nonnull String value, @Nonnull String labelKey, boolean checked) {

        /**
         * @return whether it cannot be unchecked: its value is the default, so there is nothing to go back to.
         */
        public boolean locked() {
            return checked && value.equals(setting.defaultValue());
        }
    }

    /**
     * @return whether the server uses the theme everywhere it can.
     */
    public boolean checked() {
        return !boxes.isEmpty() && boxes.stream().allMatch(Box::checked);
    }

    /**
     * @return whether no box of the card can change.
     */
    public boolean locked() {
        return boxes.stream().allMatch(Box::locked);
    }
}
