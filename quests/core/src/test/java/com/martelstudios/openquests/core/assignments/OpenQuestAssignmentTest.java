package com.martelstudios.openquests.core.assignments;

import com.martelstudios.openquests.core.assignments.policy.AssignmentPolicy;
import com.martelstudios.openquests.core.assignments.policy.PerOccasion;
import com.martelstudios.openquests.core.assignments.policy.WhileRunning;
import com.martelstudios.openquests.core.assignments.scope.AssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.PlayerAssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.UniverseAssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.WorldAssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.WorldsAssignmentScope;
import com.martelstudios.openquests.core.assignments.source.AssignmentSource;
import com.martelstudios.openquests.core.assignments.source.ConnectSource;
import com.martelstudios.openquests.core.assignments.source.EnterWorldSource;
import com.martelstudios.openquests.core.assignments.source.ScheduleSource;
import com.hypixel.hytale.codec.ExtraInfo;
import com.hypixel.hytale.codec.exception.CodecValidationException;
import com.hypixel.hytale.codec.util.RawJsonReader;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenQuestAssignmentTest {

    private static final String LAIR = "instance-Dungeons-Dungeon_Goblin-804f35fb-2c77-45b2-8a19-fa0307108597";

    @BeforeAll
    static void registerSources() {
        AssignmentSource.CODEC.register(ConnectSource.TYPE, ConnectSource.class, ConnectSource.CODEC);
    }

    @Test
    void anAssignmentReadsItsSource() throws IOException {
        ExtraInfo info = new ExtraInfo();

        assertInstanceOf(ConnectSource.class, decode("{\"Source\": { \"Type\": \"Connect\" }}", info).getSource());
        assertFalse(info.getValidationResults().hasFailed());
    }

    @Test
    void anAssignmentWithoutASourceIsRefused() {
        var error = assertThrows(CodecValidationException.class, () -> decode("{}", new ExtraInfo()));

        assertTrue(error.getMessage().contains("Key: Source"));
    }

    @Test
    void everyCopyOfTheDungeonIsEntered() {
        EnterWorldSource source = new EnterWorldSource("instance-Dungeons-Dungeon_Goblin-.*");

        assertTrue(source.matches(LAIR));
        assertFalse(new EnterWorldSource("Dungeon_Goblin").matches(LAIR));
    }

    @Test
    void enteringAnyWorldCountsWithoutAPattern() {
        assertTrue(new EnterWorldSource(null).matches(LAIR));
    }

    @Test
    void aQuestOfTheirOwnHandedOutOnceUnlessTheAssetSaysOtherwise() {
        OpenQuestAssignment assignment = new OpenQuestAssignment();

        assertInstanceOf(PlayerAssignmentScope.class, assignment.getScope());
        assertEquals(PerOccasion.ONCE, assignment.getPolicy().getPerOccasion());
    }

    @Test
    void anAssignmentWithoutAPolicyTakesTheDefaults() throws IOException {
        AssignmentPolicy policy = decode("{\"Source\": { \"Type\": \"Connect\" }}", new ExtraInfo()).getPolicy();

        assertEquals(PerOccasion.ONCE, policy.getPerOccasion());
        assertEquals(WhileRunning.STACK, policy.getWhileRunning());
        assertEquals(0, policy.getMax());
    }

    @Test
    void anAssignmentReadsItsPolicy() throws IOException {
        ExtraInfo info = new ExtraInfo();
        AssignmentPolicy policy = decode("{\"Source\": { \"Type\": \"Connect\" }, \"Policy\": { \"PerOccasion\": \"EachTime\", \"WhileRunning\": \"Wait\", \"Max\": 2 }}", info).getPolicy();

        assertEquals(PerOccasion.EACH_TIME, policy.getPerOccasion());
        assertEquals(WhileRunning.WAIT, policy.getWhileRunning());
        assertEquals(2, policy.getMax());
        assertFalse(info.getValidationResults().hasFailed());
    }

    @Test
    void aWorldScopeTakesTheWorldEntered() {
        assertNull(assignment(new EnterWorldSource("instance-Dungeons-Dungeon_Goblin-.*"), new WorldAssignmentScope(null)).findInconsistency());
    }

    @Test
    void aWorldScopeNamesItsWorldsWhenTheSourceHasNone() {
        assertNotNull(assignment(new ConnectSource(), new WorldAssignmentScope(null)).findInconsistency());
        assertNull(assignment(new ConnectSource(), new WorldAssignmentScope("Arena_.*")).findInconsistency());
    }

    @Test
    void enteringOneWorldCanStartAQuestInOthers() {
        assertNull(assignment(new EnterWorldSource("Hub"), new WorldAssignmentScope("Arena_.*")).findInconsistency());
    }

    @Test
    void aGroupOfWorldsIsNamedByItsPatternOrByTheWorldsItsSourceHappensIn() {
        assertNull(assignment(new EnterWorldSource("Arena_.*"), new WorldsAssignmentScope(null)).findInconsistency());
        assertNull(assignment(new ScheduleSource("2026-10-04T00:00:00Z", "P1D"), new WorldsAssignmentScope("Arena_.*")).findInconsistency());
        assertNotNull(assignment(new ScheduleSource("2026-10-04T00:00:00Z", "P1D"), new WorldsAssignmentScope(null)).findInconsistency());
    }

    @Test
    void theServerAndThePlayerNeedNoWorld() {
        assertNull(assignment(new ConnectSource(), new UniverseAssignmentScope()).findInconsistency());
        assertNull(assignment(new ConnectSource(), new PlayerAssignmentScope()).findInconsistency());
    }

    @Test
    void aMalformedPatternIsRefused() {
        assertNotNull(assignment(new EnterWorldSource("instance-("), new PlayerAssignmentScope()).findInconsistency());
        assertNotNull(assignment(new EnterWorldSource(null), new WorldAssignmentScope("instance-(")).findInconsistency());
    }

    private static OpenQuestAssignment assignment(AssignmentSource source, AssignmentScope scope) {
        OpenQuestAssignment assignment = new OpenQuestAssignment();
        assignment.source = source;
        assignment.scope = scope;
        return assignment;
    }

    private static OpenQuestAssignment decode(String json, ExtraInfo info) throws IOException {
        try (var reader = RawJsonReader.fromBuffer(json.toCharArray())) {
            return OpenQuestAssignment.CODEC.decodeJson(reader, info);
        }
    }
}
