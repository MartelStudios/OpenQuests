package com.martelstudios.openquests.core.persistence.migration;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class V6OccasionKeysTest {
    private final V6OccasionKeys keys = new V6OccasionKeys(id -> Optional.ofNullable(Map.of(
            "welcome", "Connect", "arrival", "EnterWorld", "plugin", "MyPluginSource").get(id)));

    @Test
    void onceUnderConnectBecomesConnect() {
        assertEquals("connect", keys.rewrite("welcome", "once"));
    }

    @Test
    void onceUnderEnterWorldBecomesEnter() {
        assertEquals("enter", keys.rewrite("arrival", "once"));
    }

    @Test
    void aWorldKeyBecomesEnterAtWorld() {
        String world = "world:" + UUID.randomUUID();
        assertEquals("enter@" + world, keys.rewrite("arrival", world));
        assertEquals("enter@" + world, keys.rewrite("gone", world));
    }

    @Test
    void otherKeysStayUnchanged() {
        assertEquals("once", keys.rewrite("plugin", "once"));
        assertEquals("once", keys.rewrite("gone", "once"));
        assertEquals("period:2026-01-01", keys.rewrite("welcome", "period:2026-01-01"));
        assertEquals("event:boss", keys.rewrite("arrival", "event:boss"));
    }

    @Test
    void v6KeysAreLeftAlone() {
        String world = "enter@world:" + UUID.randomUUID();
        assertEquals("connect", keys.rewrite("welcome", "connect"));
        assertEquals("enter", keys.rewrite("arrival", "enter"));
        assertEquals(world, keys.rewrite("arrival", world));
    }
}
