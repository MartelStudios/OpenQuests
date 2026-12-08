package com.martelstudios.openquests.extension.themes;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestThemeSettingsTest {

    @Test
    void writesDefaultsOnFirstLoad(@TempDir Path dataDirectory) throws IOException {
        new QuestThemeSettings().load(dataDirectory);

        String content = Files.readString(dataDirectory.resolve("themes.json"));
        assertTrue(content.contains("\"Journal\"") && content.contains("\"Hud\"") && content.contains("\"Classic\""), content);
    }

    @Test
    void readsSavedChoice(@TempDir Path dataDirectory) throws IOException {
        Files.writeString(dataDirectory.resolve("themes.json"), "{ \"Journal\": \"Cinematic\" }");
        QuestThemeSettings settings = new QuestThemeSettings();

        settings.load(dataDirectory);

        assertEquals("Cinematic", settings.getJournal());
        assertEquals("Classic", settings.getHud());
    }

    @Test
    void setterPersists(@TempDir Path dataDirectory) {
        QuestThemeSettings settings = new QuestThemeSettings();
        settings.load(dataDirectory);

        settings.setHud("Cinematic");

        QuestThemeSettings reloaded = new QuestThemeSettings();
        reloaded.load(dataDirectory);
        assertEquals("Cinematic", reloaded.getHud());
    }

    @Test
    void unreadableFileKeepsDefaults(@TempDir Path dataDirectory) throws IOException {
        Files.writeString(dataDirectory.resolve("themes.json"), "{ not json");
        QuestThemeSettings settings = new QuestThemeSettings();

        settings.load(dataDirectory);

        assertEquals("Classic", settings.getJournal());
        assertEquals("Classic", settings.getHud());
    }
}
