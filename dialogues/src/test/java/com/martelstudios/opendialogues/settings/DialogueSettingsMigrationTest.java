package com.martelstudios.opendialogues.settings;

import com.hypixel.hytale.codec.ExtraInfo;
import com.martelstudios.opendialogues.displays.DisplayRules;
import com.martelstudios.opensettings.SettingValues;
import com.martelstudios.opensettings.SettingsRegistry;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.storage.disk.DiskSettingsStorage;
import org.bson.BsonDocument;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DialogueSettingsMigrationTest {

    @TempDir
    Path directory;

    private OpenSettings settings;

    @BeforeEach
    void install() {
        settings = new OpenSettings(new SettingValues(new DiskSettingsStorage(directory)), new SettingsRegistry(), event -> {});
    }

    @Test
    void copiesDefaultDisplayOnce() {
        DisplayRules rules = decode("{ \"Default\": \"Chat\" }");

        assertTrue(DialogueSettingsMigration.migrate(rules, settings));
        assertEquals("Chat", settings.readServer(DialogueSettings.DEFAULT_DISPLAY));

        settings.write(null, DialogueSettings.DEFAULT_DISPLAY, "Page");
        assertFalse(DialogueSettingsMigration.migrate(rules, settings));
        assertEquals("Page", settings.readServer(DialogueSettings.DEFAULT_DISPLAY));
    }

    @Test
    void keepsExistingSettingValue() {
        settings.write(null, DialogueSettings.DEFAULT_DISPLAY, "Cinematic");

        assertTrue(DialogueSettingsMigration.migrate(decode("{ \"Default\": \"Chat\" }"), settings));
        assertEquals("Cinematic", settings.readServer(DialogueSettings.DEFAULT_DISPLAY));
    }

    @Test
    void rulesStayInConfig() {
        DisplayRules rules = decode("{ \"Default\": \"Chat\", \"Rules\": [ { \"Target\": \"*\", \"Display\": \"Page\" } ] }");

        DialogueSettingsMigration.migrate(rules, settings);

        BsonDocument saved = DisplayRules.CODEC.encode(rules, new ExtraInfo()).asDocument();
        assertFalse(saved.containsKey("Default"), saved.toJson());
        assertEquals(1, saved.getArray("Rules").size());
    }

    private static DisplayRules decode(String json) {
        return DisplayRules.CODEC.decode(BsonDocument.parse(json), new ExtraInfo());
    }
}
