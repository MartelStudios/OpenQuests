package com.martelstudios.openquests.extension.hud;

import com.martelstudios.openquests.core.models.HudSettings;
import com.martelstudios.openquests.extension.settings.InstalledSettings;
import com.martelstudios.openquests.extension.settings.QuestSettings;
import com.martelstudios.opensettings.api.OpenSettings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QuestHudDefaultsTest {

    @AfterEach
    void uninstall() {
        OpenSettings.install(null);
    }

    @Test
    void theDefaultsAreTheBuiltInOnesUntilChanged(@TempDir Path directory) {
        InstalledSettings.install(directory);

        assertEquals(HudSettings.BUILT_IN, new QuestHudDefaults().get());
    }

    @Test
    void anOverrideChangesOnlyTheFieldsItSets(@TempDir Path directory) {
        OpenSettings settings = InstalledSettings.install(directory);
        QuestHudDefaults defaults = new QuestHudDefaults();

        defaults.override(new HudSettings(null, HudSettings.Side.LEFT, null, 300));

        assertEquals(new HudSettings(true, HudSettings.Side.LEFT, 24, 300), defaults.get());
        assertEquals(300, settings.readServer(QuestSettings.HUD_TOP));
    }

    @Test
    void aResetPutsTheBuiltInOnesBack(@TempDir Path directory) {
        InstalledSettings.install(directory);
        QuestHudDefaults defaults = new QuestHudDefaults();
        defaults.override(new HudSettings(false, null, null, null));

        defaults.reset();

        assertEquals(HudSettings.BUILT_IN, defaults.get());
    }
}
