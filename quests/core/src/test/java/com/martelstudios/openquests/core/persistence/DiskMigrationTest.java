package com.martelstudios.openquests.core.persistence;

import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.AssignmentRecord;
import com.martelstudios.openquests.core.persistence.disk.DiskQuestStorage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiskMigrationTest {
    static {
        AbstractQuestProgression.CODEC.register(TestQuestProgression.TYPE, TestQuestProgression.class, TestQuestProgression.CODEC);
    }

    @TempDir Path folder;

    @Test
    void aV5StoreReadsV6KeysAfterTheFirstStart() throws IOException {
        Path root = folder.resolve("quests");
        DiskQuestStorage storage = open(root);
        V5Saves saves = new V5Saves().write(storage);

        storage.migrateOccasionKeys(V5Saves.KEYS);

        saves.assertKeys(storage, 1);
        assertEquals("7", Files.readString(root.resolve("storage-version")).trim());
        saves.assertKeys(open(root.resolveSibling("quests-v5-backup")), 0);
        assertFalse(Files.exists(root.resolveSibling("quests-v5-backup").resolve("storage-version")));

        storage.migrateOccasionKeys(V5Saves.KEYS);
        saves.assertKeys(storage, 1);
    }

    @Test
    void aMigratedStoreIsLeftAlone() {
        Path root = folder.resolve("quests");
        DiskQuestStorage storage = open(root);
        new V5Saves().write(storage);
        storage.migrateOccasionKeys(V5Saves.KEYS);

        storage.claimAssignment(V5Saves.HOLDER, "welcome", "Qwelcome",
                storage.loadAssignments(V5Saves.HOLDER).get("welcome", "Qwelcome"), new AssignmentRecord(2, 1L, "once"));
        storage.migrateOccasionKeys(V5Saves.KEYS);

        assertEquals("once", storage.loadAssignments(V5Saves.HOLDER).get("welcome", "Qwelcome").getOccasion());
    }

    @Test
    void anEmptyStoreGetsItsMarker() {
        Path root = folder.resolve("quests");
        open(root).migrateOccasionKeys(V5Saves.KEYS);

        assertTrue(Files.exists(root.resolve("storage-version")));
        assertFalse(Files.exists(root.resolveSibling("quests-v5-backup")));
    }

    @Test
    void anUnreadableFileStopsTheMigrationAndIsNamed() throws IOException {
        Path root = folder.resolve("quests");
        DiskQuestStorage storage = open(root);
        Files.writeString(root.resolve("progressions").resolve("broken.json"), "{not json");

        QuestStorageException failure = org.junit.jupiter.api.Assertions.assertThrows(QuestStorageException.class,
                () -> storage.migrateOccasionKeys(V5Saves.KEYS));

        assertTrue(failure.getMessage().contains("broken.json"), failure.getMessage());
        assertFalse(Files.exists(root.resolve("storage-version")));
    }

    private static DiskQuestStorage open(Path root) {
        DiskQuestStorage storage = new DiskQuestStorage(root);
        storage.start();
        return storage;
    }
}
