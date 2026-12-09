package com.martelstudios.openquests.core.persistence.migration;

import com.hypixel.hytale.codec.ExtraInfo;
import com.martelstudios.openquests.core.assignments.source.AssignmentSource;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsConnectSource;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsEnterWorldSource;
import com.martelstudios.openquests.core.assignments.OpenQuestAssignment;
import com.martelstudios.openquests.core.models.AssignmentRecord;
import com.martelstudios.openquests.core.persistence.disk.DiskQuestStorage;
import org.bson.BsonDocument;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Locks the source type names the migration maps {@code once} on to what a pack writes.
 */
class V6MigrationTest {

    @BeforeAll
    static void registerSources() {
        AssignmentSource.CODEC.register(OpenQuestsConnectSource.TYPE, OpenQuestsConnectSource.class, OpenQuestsConnectSource.CODEC);
        AssignmentSource.CODEC.register(OpenQuestsEnterWorldSource.TYPE, OpenQuestsEnterWorldSource.class, OpenQuestsEnterWorldSource.CODEC);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Connect", "EnterWorld"})
    void aSourceReadsBackUnderTheTypeItWasWrittenWith(String type) {
        AssignmentSource source = AssignmentSource.CODEC.decode(BsonDocument.parse("{\"Type\": \"" + type + "\"}"), ExtraInfo.THREAD_LOCAL.get());

        assertEquals(type, V6Migration.sourceTypeOf(source));
    }

    @Test
    void aPackStillV5StopsTheMigrationBeforeAnythingIsWritten(@TempDir Path folder) throws IOException {
        Path root = folder.resolve("quests");
        DiskQuestStorage storage = new DiskQuestStorage(root);
        storage.start();
        storage.claimAssignment("universe", "OldWelcome", "Q", null, new AssignmentRecord(1, 1L, "once"));
        // As a v5 asset loads: its Trigger is not read, so it has no Source
        OpenQuestAssignment v5 = new OpenQuestAssignment() {
            {
                id = "OldWelcome";
            }
        };

        IllegalStateException refusal = assertThrows(IllegalStateException.class, () -> V6Migration.run(storage, List.of(v5), Set.of()));

        assertTrue(refusal.getMessage().contains("OldWelcome"), refusal.getMessage());
        assertTrue(refusal.getMessage().contains("tools/migrate-v6/migrate-v6.mjs"), refusal.getMessage());
        assertFalse(Files.exists(root.resolve("storage-version")));
        assertFalse(Files.exists(root.resolveSibling("quests-v5-backup")));
        assertEquals("once", storage.loadAssignments("universe").get("OldWelcome", "Q").getOccasion());
    }

    @Test
    void aV5AssignmentRefusedAtLoadStopsTheMigrationToo(@TempDir Path folder) throws IOException {
        Path root = folder.resolve("quests");
        DiskQuestStorage storage = new DiskQuestStorage(root);
        storage.start();
        storage.claimAssignment("universe", "OldWelcome", "Q", null, new AssignmentRecord(1, 1L, "once"));

        // Refused at load, the assignment is not in the store: its source type is unknown
        IllegalStateException refusal = assertThrows(IllegalStateException.class, () -> V6Migration.run(storage, List.of(), Set.of("OldWelcome")));

        assertTrue(refusal.getMessage().contains("OldWelcome"), refusal.getMessage());
        assertTrue(refusal.getMessage().contains("tools/migrate-v6/migrate-v6.mjs"), refusal.getMessage());
        assertFalse(Files.exists(root.resolve("storage-version")));
    }
}
