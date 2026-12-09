package com.martelstudios.opendialogues.settings;

import com.martelstudios.opendialogues.displays.DisplayRules;
import com.martelstudios.opendialogues.displays.impl.page.PageDisplay;
import com.martelstudios.opensettings.api.OpenSettings;

import javax.annotation.Nonnull;

/**
 * Moves the default display OpenDialogues 3 kept in its {@code Displays} config into OpenSettings.
 * Never overwrites a value OpenSettings already holds.
 */
public final class DialogueSettingsMigration {

    private DialogueSettingsMigration() {}

    /**
     * Takes the config's {@code Default} out of {@code rules}, copying it when it differs from the built-in one.
     *
     * @return whether the config held one, so the caller saves it without.
     */
    public static boolean migrate(@Nonnull DisplayRules rules, @Nonnull OpenSettings settings) {
        String legacy = rules.takeLegacyDefault();
        if (legacy == null) return false;

        if (!legacy.equals(PageDisplay.ID) && !settings.isSet(null, DialogueSettings.DEFAULT_DISPLAY)) {
            settings.write(null, DialogueSettings.DEFAULT_DISPLAY, legacy);
        }
        return true;
    }
}
