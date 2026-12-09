package com.martelstudios.openquests.extension.themes;

import com.martelstudios.openquests.extension.settings.QuestSettings;
import com.martelstudios.opensettings.api.OpenSettings;

import javax.annotation.Nonnull;

/**
 * The themes the server draws its journal and HUD with, kept as server settings in OpenSettings so
 * the command and the settings screen change the same choice.
 */
public final class QuestThemeSettings {

    /**
     * @return the id of the journal theme the server chose, drawable or not.
     */
    @Nonnull
    public String getJournal() {
        return OpenSettings.get().readServer(QuestSettings.JOURNAL_THEME);
    }

    /**
     * @return the id of the HUD theme the server chose, drawable or not.
     */
    @Nonnull
    public String getHud() {
        return OpenSettings.get().readServer(QuestSettings.HUD_THEME);
    }

    /**
     * Saves the journal theme, drawn from the next time a journal opens.
     */
    public void setJournal(@Nonnull String id) {
        OpenSettings.get().write(null, QuestSettings.JOURNAL_THEME, id);
    }

    /**
     * Saves the HUD theme.
     */
    public void setHud(@Nonnull String id) {
        OpenSettings.get().write(null, QuestSettings.HUD_THEME, id);
    }
}
