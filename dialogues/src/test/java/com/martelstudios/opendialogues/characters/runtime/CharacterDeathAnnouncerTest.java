package com.martelstudios.opendialogues.characters.runtime;

import com.hypixel.hytale.protocol.FormattedMessage;
import com.martelstudios.opendialogues.settings.DialogueSettings;
import com.martelstudios.opensettings.SettingValues;
import com.martelstudios.opensettings.SettingsRegistry;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.storage.disk.DiskSettingsStorage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CharacterDeathAnnouncerTest {

    @Test
    void theDrawnNameIsTranslatedNotShownAsAKey() {
        FormattedMessage message = CharacterDeathAnnouncer.message("names.sorrel", "farmer.epithet").getFormattedMessage();

        assertEquals("opendialogues.character.death.named", message.messageId);
        assertEquals("names.sorrel", message.messageParams.get("name").messageId);
        assertEquals("farmer.epithet", message.messageParams.get("epithet").messageId);
    }

    @Test
    void theLineFitsWhatTheNpcHas() {
        assertEquals("opendialogues.character.death.name", CharacterDeathAnnouncer.message("names.sorrel", null).getFormattedMessage().messageId);
        assertEquals("opendialogues.character.death.epithet", CharacterDeathAnnouncer.message(null, "farmer.epithet").getFormattedMessage().messageId);
        assertNull(CharacterDeathAnnouncer.message(null, null));
    }

    @AfterEach
    void uninstall() {
        OpenSettings.install(null);
    }

    @Test
    void playerWhoTurnedMessagesOffGetsNone(@TempDir Path directory) {
        OpenSettings settings = new OpenSettings(new SettingValues(new DiskSettingsStorage(directory)), new SettingsRegistry(), event -> {});
        OpenSettings.install(settings);
        UUID quiet = UUID.randomUUID();
        settings.write(quiet, DialogueSettings.DEATH_MESSAGES, false);

        assertFalse(CharacterDeathAnnouncer.wantsDeathMessages(quiet));
        assertTrue(CharacterDeathAnnouncer.wantsDeathMessages(UUID.randomUUID()));
    }
}
