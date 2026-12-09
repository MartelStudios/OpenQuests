package com.martelstudios.opensettings;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.codecs.EnumCodec;
import com.martelstudios.opensettings.api.Setting;
import com.martelstudios.opensettings.storage.SettingsStorageException;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingValuesTest {

    enum Side { LEFT, RIGHT }

    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final Setting<Integer> TOP = Setting.player("openquests", "hud.top", Codec.INTEGER, 24).validatedBy(value -> value >= 0);
    private static final Setting<Side> SIDE = Setting.player("openquests", "hud.side", new EnumCodec<>(Side.class), Side.RIGHT);
    private static final Setting<String> THEME = Setting.server("openquests", "theme", Codec.STRING, "Classic");

    private final MemoryStorage storage = new MemoryStorage();
    private final SettingValues values = new SettingValues(storage);

    @Test
    void unsetPlayerReadsServerDefault() {
        values.write(TOP, null, 40);

        assertEquals(40, values.read(TOP, PLAYER));
    }

    @Test
    void unsetServerReadsDeclaredDefault() {
        assertEquals(24, values.read(TOP, PLAYER));
        assertEquals("Classic", values.read(THEME, null));
    }

    @Test
    void playerValueWinsOverServer() {
        values.write(TOP, null, 40);
        values.write(TOP, PLAYER, 60);

        assertEquals(60, values.read(TOP, PLAYER));
        assertEquals(40, values.readServer(TOP));
    }

    @Test
    void serverSettingIgnoresPlayer() {
        assertThrows(IllegalArgumentException.class, () -> values.write(THEME, PLAYER, "Dark"));
    }

    @Test
    void clearReturnsToServerDefault() {
        values.write(TOP, null, 40);
        values.write(TOP, PLAYER, 60);
        values.clear(TOP, PLAYER);

        assertEquals(40, values.read(TOP, PLAYER));
    }

    @Test
    void undecodableValueFallsBack() {
        storage.players.put(PLAYER, Map.of(SIDE.id(), "\"UP\""));
        values.write(SIDE, null, Side.LEFT);

        assertEquals(Side.LEFT, values.read(SIDE, PLAYER));
    }

    @Test
    void invalidValueIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> values.write(TOP, PLAYER, -1));
    }

    @Test
    void writesReachTheStorage() {
        values.write(TOP, PLAYER, 60);
        values.write(THEME, null, "Dark");

        assertEquals("60", storage.players.get(PLAYER).get(TOP.id()));
        assertEquals("\"Dark\"", storage.server.get("openquests").get(THEME.id()));
    }

    @Test
    void storedValuesSurviveANewInstance() {
        values.write(TOP, PLAYER, 60);

        assertEquals(60, new SettingValues(storage).read(TOP, PLAYER));
    }

    @Test
    void unreadablePlayerLayerFallsBackUntilReloaded() {
        values.write(TOP, null, 40);
        storage.putPlayer(PLAYER, TOP.id(), "60");
        storage.broken = true;

        assertEquals(40, values.read(TOP, PLAYER));

        storage.broken = false;
        values.load(PLAYER);
        assertEquals(60, values.read(TOP, PLAYER));
    }

    @Test
    void failedSaveKeepsTheShownValue() {
        values.write(TOP, PLAYER, 40);
        storage.broken = true;

        assertThrows(SettingsStorageException.class, () -> values.write(TOP, PLAYER, 60));
        assertEquals(40, values.read(TOP, PLAYER));
    }

    @Test
    void anotherServerWritingAnotherKeyIsKept() {
        SettingValues other = new SettingValues(storage);
        values.readServer(THEME);

        other.write(TOP, null, 40);
        values.write(THEME, null, "Dark");

        assertEquals("40", storage.loadServer("openquests").get(TOP.id()));
    }

    @Test
    void isSetOnlyForTheLayerWritten() {
        values.write(TOP, null, 40);

        assertTrue(values.isSet(TOP, null));
        assertFalse(values.isSet(TOP, PLAYER));
        values.clear(TOP, null);
        assertFalse(values.isSet(TOP, null));
    }
}
