package com.martelstudios.opensettings.api;

import com.hypixel.hytale.codec.Codec;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingTest {

    @Test
    void idJoinsNamespaceAndKey() {
        Setting<String> setting = Setting.player("openquests", "hud.side", Codec.STRING, "RIGHT");

        assertEquals("openquests:hud.side", setting.id());
        assertEquals(SettingScope.PLAYER, setting.scope());
    }

    @Test
    void equalityIgnoresDefault() {
        assertEquals(Setting.server("openquests", "theme", Codec.STRING, "Classic"), Setting.server("openquests", "theme", Codec.STRING, "Dark"));
    }

    @Test
    void blankNamespaceOrKeyIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> Setting.server(" ", "theme", Codec.STRING, "Classic"));
        assertThrows(IllegalArgumentException.class, () -> Setting.server("openquests", "", Codec.STRING, "Classic"));
    }

    @Test
    void keyWithColonIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> Setting.server("openquests", "hud:side", Codec.STRING, "Classic"));
    }

    @Test
    void validatorRejects() {
        Setting<Integer> setting = Setting.player("openquests", "hud.top", Codec.INTEGER, 24).validatedBy(value -> value >= 0);

        assertFalse(setting.accepts(-1));
        assertTrue(setting.accepts(0));
    }
}
