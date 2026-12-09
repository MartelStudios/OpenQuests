package com.martelstudios.opensettings.storage.jdbc;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcSettingsStorageTest {

    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private JdbcSettingsStorage storage;
    private String url;

    @BeforeEach
    void open() {
        url = "jdbc:h2:mem:settings" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
        storage = open(url);
    }

    @AfterEach
    void close() {
        storage.close();
    }

    private static JdbcSettingsStorage open(String url) {
        return new JdbcSettingsStorage(url, null, null, null, null, "opensettings_", 2, 5, true, SqlDialect.fromUrl(url));
    }

    @Test
    void roundTripsServerAndPlayer() {
        storage.putServer("openquests", "openquests:theme", "\"Dark\"");
        storage.putPlayer(PLAYER, "openquests:hud.top", "60");

        JdbcSettingsStorage reopened = open(url);
        try {
            assertEquals(Map.of("openquests:theme", "\"Dark\""), reopened.loadServer("openquests"));
            assertEquals(Map.of("openquests:hud.top", "60"), reopened.loadPlayer(PLAYER));
        } finally {
            reopened.close();
        }
    }

    @Test
    void missingRowsLoadEmpty() {
        assertTrue(storage.loadServer("openquests").isEmpty());
        assertTrue(storage.loadPlayer(PLAYER).isEmpty());
    }

    @Test
    void putTouchesOnlyItsKey() {
        storage.putPlayer(PLAYER, "openquests:hud.top", "60");
        storage.putPlayer(PLAYER, "openquests:hud.offset", "10");
        storage.putPlayer(PLAYER, "openquests:hud.top", null);

        assertEquals(Map.of("openquests:hud.offset", "10"), storage.loadPlayer(PLAYER));
    }

    @Test
    void namespacesStayApart() {
        storage.putServer("openquests", "openquests:theme", "\"Dark\"");
        storage.putServer("opendialogues", "opendialogues:display", "\"Page\"");

        assertEquals(Map.of("openquests:theme", "\"Dark\""), storage.loadServer("openquests"));
    }
}
