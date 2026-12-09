package com.martelstudios.openquests.extension.themes;

import com.martelstudios.openquests.extension.settings.InstalledSettings;
import com.martelstudios.openquests.extension.settings.QuestSettings;
import com.martelstudios.opensettings.api.OpenSettings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QuestThemeSettingsTest {

    @AfterEach
    void uninstall() {
        OpenSettings.install(null);
    }

    @Test
    void classicUntilChosen(@TempDir Path directory) {
        InstalledSettings.install(directory);

        assertEquals("Classic", new QuestThemeSettings().getJournal());
        assertEquals("Classic", new QuestThemeSettings().getHud());
    }

    @Test
    void readsTheServerSetting(@TempDir Path directory) {
        InstalledSettings.install(directory).write(null, QuestSettings.JOURNAL_THEME, "Cinematic");

        assertEquals("Cinematic", new QuestThemeSettings().getJournal());
    }

    @Test
    void setterWritesTheServerSetting(@TempDir Path directory) {
        OpenSettings settings = InstalledSettings.install(directory);

        new QuestThemeSettings().setHud("Cinematic");

        assertEquals("Cinematic", settings.readServer(QuestSettings.HUD_THEME));
    }
}
