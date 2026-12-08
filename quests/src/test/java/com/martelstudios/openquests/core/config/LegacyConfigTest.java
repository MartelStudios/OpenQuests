package com.martelstudios.openquests.core.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class LegacyConfigTest {

    @TempDir
    Path mods;

    private Path data() {
        return mods.resolve("MartelStudios_OpenQuests");
    }

    private Path old() {
        return mods.resolve("MartelStudios_OpenQuestsCore");
    }

    @Test
    void copiesTheOldConfig() throws IOException {
        Files.createDirectories(old());
        Files.writeString(old().resolve("config.json"), "{\"Storage\":{\"Type\":\"Jdbc\"}}");

        LegacyConfig.carryOver(data());

        assertEquals("{\"Storage\":{\"Type\":\"Jdbc\"}}", Files.readString(data().resolve("config.json")));
    }

    @Test
    void keepsANewConfig() throws IOException {
        Files.createDirectories(old());
        Files.createDirectories(data());
        Files.writeString(old().resolve("config.json"), "old");
        Files.writeString(data().resolve("config.json"), "new");

        LegacyConfig.carryOver(data());

        assertEquals("new", Files.readString(data().resolve("config.json")));
    }

    @Test
    void doesNothingWithoutAnOldConfig() {
        LegacyConfig.carryOver(data());

        assertFalse(Files.exists(data().resolve("config.json")));
    }
}
