package com.martelstudios.openquests.extension.hud;

import com.martelstudios.openquests.core.models.HudSettings;
import com.martelstudios.openquests.extension.settings.QuestSettings;
import com.martelstudios.opensettings.api.OpenSettings;

import javax.annotation.Nonnull;

/**
 * Where the quest tracker sits for a player who chose nothing: the server layer of the HUD settings
 * in OpenSettings, which the settings screen's admin page edits too.
 */
public final class QuestHudDefaults {

    /**
     * @return what a player who chose nothing gets, every field set.
     */
    @Nonnull
    public HudSettings get() {
        return QuestSettings.hud(OpenSettings.get(), null);
    }

    /**
     * Changes the defaults field by field: what {@code choice} leaves out stays as it was. Players
     * who chose something keep it.
     */
    public void override(@Nonnull HudSettings choice) {
        QuestSettings.choose(OpenSettings.get(), null, choice);
    }

    /**
     * Puts the built-in defaults back.
     */
    public void reset() {
        QuestSettings.reset(OpenSettings.get(), null);
    }
}
