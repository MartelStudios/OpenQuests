package com.martelstudios.openquests.extension.settings;

import com.martelstudios.openquests.core.models.HudSettings;
import com.martelstudios.opensettings.SettingValues;
import com.martelstudios.opensettings.SettingsRegistry;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.storage.disk.DiskSettingsStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestSettingsMigrationTest {

    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @TempDir
    Path dataDirectory;

    @TempDir
    Path settingsDirectory;

    private OpenSettings settings;

    @BeforeEach
    void install() {
        settings = new OpenSettings(new SettingValues(new DiskSettingsStorage(settingsDirectory)), new SettingsRegistry(), event -> {});
    }

    @Test
    void copiesHudDefaultsOnce() throws IOException {
        Files.writeString(dataDirectory.resolve("hud.json"), "{ \"Side\": \"Left\", \"Top\": 300 }");

        QuestSettingsMigration.migrateServer(dataDirectory, settings);

        assertEquals(HudSettings.Side.LEFT, settings.readServer(QuestSettings.HUD_SIDE));
        assertEquals(300, settings.readServer(QuestSettings.HUD_TOP));
        assertFalse(settings.isSet(null, QuestSettings.HUD_OFFSET));
    }

    @Test
    void copiesThemes() throws IOException {
        Files.writeString(dataDirectory.resolve("themes.json"), "{ \"Journal\": \"Dark\", \"Hud\": \"Classic\" }");

        QuestSettingsMigration.migrateServer(dataDirectory, settings);

        assertEquals("Dark", settings.readServer(QuestSettings.JOURNAL_THEME));
        assertEquals("Classic", settings.readServer(QuestSettings.HUD_THEME));
    }

    @Test
    void doesNotOverwriteExistingValue() throws IOException {
        settings.write(null, QuestSettings.HUD_TOP, 50);
        Files.writeString(dataDirectory.resolve("hud.json"), "{ \"Top\": 300 }");

        QuestSettingsMigration.migrateServer(dataDirectory, settings);

        assertEquals(50, settings.readServer(QuestSettings.HUD_TOP));
    }

    @Test
    void renamesMigratedFiles() throws IOException {
        Files.writeString(dataDirectory.resolve("hud.json"), "{ \"Top\": 300 }");
        Files.writeString(dataDirectory.resolve("themes.json"), "{ \"Journal\": \"Dark\" }");

        QuestSettingsMigration.migrateServer(dataDirectory, settings);

        assertFalse(Files.exists(dataDirectory.resolve("hud.json")));
        assertTrue(Files.exists(dataDirectory.resolve("hud.json.migrated")));
        assertTrue(Files.exists(dataDirectory.resolve("themes.json.migrated")));
    }

    @Test
    void secondRunIsNoOp() throws IOException {
        Files.writeString(dataDirectory.resolve("hud.json"), "{ \"Top\": 300 }");
        QuestSettingsMigration.migrateServer(dataDirectory, settings);
        settings.write(null, QuestSettings.HUD_TOP, 50);

        QuestSettingsMigration.migrateServer(dataDirectory, settings);

        assertEquals(50, settings.readServer(QuestSettings.HUD_TOP));
    }

    @Test
    void copiesPlayerChoice() {
        boolean copied = QuestSettingsMigration.migratePlayer(PLAYER, new HudSettings(false, null, 10, null), settings);

        assertTrue(copied);
        assertEquals(false, settings.read(PLAYER, QuestSettings.HUD_VISIBLE));
        assertEquals(10, settings.read(PLAYER, QuestSettings.HUD_OFFSET));
        assertFalse(settings.isSet(PLAYER, QuestSettings.HUD_SIDE));
    }

    @Test
    void emptyPlayerChoiceCopiesNothing() {
        assertFalse(QuestSettingsMigration.migratePlayer(PLAYER, HudSettings.NONE, settings));
    }
}
