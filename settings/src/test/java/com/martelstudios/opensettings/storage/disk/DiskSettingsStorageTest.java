package com.martelstudios.opensettings.storage.disk;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiskSettingsStorageTest {

    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000001");

    @TempDir
    Path directory;

    @Test
    void roundTripsServerAndPlayer() {
        DiskSettingsStorage storage = new DiskSettingsStorage(directory);
        storage.putServer("openquests", "openquests:theme", "\"Dark\"");
        storage.putPlayer(PLAYER, "openquests:hud.top", "60");
        storage.putPlayer(PLAYER, "openquests:hud.visible", "false");

        DiskSettingsStorage reopened = new DiskSettingsStorage(directory);
        assertEquals(Map.of("openquests:theme", "\"Dark\""), reopened.loadServer("openquests"));
        assertEquals(Map.of("openquests:hud.top", "60", "openquests:hud.visible", "false"), reopened.loadPlayer(PLAYER));
    }

    @Test
    void missingFileLoadsEmpty() {
        DiskSettingsStorage storage = new DiskSettingsStorage(directory);

        assertTrue(storage.loadServer("openquests").isEmpty());
        assertTrue(storage.loadPlayer(PLAYER).isEmpty());
    }

    @Test
    void putTouchesOnlyItsKey() {
        DiskSettingsStorage storage = new DiskSettingsStorage(directory);
        storage.putPlayer(PLAYER, "openquests:hud.top", "60");
        storage.putPlayer(PLAYER, "openquests:hud.offset", "10");
        storage.putPlayer(PLAYER, "openquests:hud.top", null);

        assertEquals(Map.of("openquests:hud.offset", "10"), storage.loadPlayer(PLAYER));
    }
}
