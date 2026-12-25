package com.martelstudios.openmenu.storage;

import com.martelstudios.openmenu.domain.ShortcutRule;
import com.martelstudios.openmenu.domain.ShortcutRules;
import com.martelstudios.opensettings.SettingValues;
import com.martelstudios.opensettings.SettingsRegistry;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.storage.disk.DiskSettingsStorage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StoredShortcutRulesTest {
    private static StoredShortcutRules open(Path directory) {
        return new StoredShortcutRules(new OpenSettings(new SettingValues(new DiskSettingsStorage(directory)), new SettingsRegistry(), event -> {}));
    }

    @Test
    void preservesOrderAndExplicitEmptyListAcrossRestarts(@TempDir Path directory) {
        assertEquals(ShortcutRules.NONE, open(directory).read());
        var rules = new ShortcutRules(List.of(new ShortcutRule("events show", true), new ShortcutRule("*", false)));
        assertTrue(open(directory).update(current -> rules));
        assertFalse(open(directory).update(current -> rules));
        assertEquals(rules, open(directory).read());
        assertTrue(open(directory).update(current -> ShortcutRules.NONE));
        assertEquals(ShortcutRules.NONE, open(directory).read());
    }

    @Test
    void malformedStorageBlocksShortcutsUntilAnEditorRepairsIt(@TempDir Path directory) throws Exception {
        var file = directory.resolve("server/openmenu.json");
        Files.createDirectories(file.getParent());
        for (String invalid : List.of("bad rule", "allow /events", "deny ")) {
            var original = """
                    {"openmenu:rules.v1":["allow events","%s"]}
                    """.formatted(invalid);
            Files.writeString(file, original);
            var stored = open(directory);
            assertEquals(ShortcutRules.DENY_ALL, stored.read());
            assertEquals(original, Files.readString(file));
            assertTrue(stored.update(rules -> rules.without("*")));
            assertEquals(ShortcutRules.NONE, open(directory).read());
        }
    }
}
