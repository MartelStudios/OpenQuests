package com.martelstudios.openquests.core.assignments;

import com.martelstudios.openquests.core.assignments.pick.OpenQuestsAllPick;
import com.martelstudios.openquests.core.assignments.pick.AssignmentPick;
import com.martelstudios.openquests.core.assignments.pick.OpenQuestsOnePick;
import com.martelstudios.openquests.core.assignments.policy.OpenQuestsAssignmentPolicy;
import com.martelstudios.openquests.core.assignments.policy.PerOccasion;
import com.martelstudios.openquests.core.assignments.policy.WhileRunning;
import com.martelstudios.openquests.core.assignments.scope.AssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.OpenQuestsChainAssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.OpenQuestsPlayerAssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.OpenQuestsUniverseAssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.OpenQuestsWorldAssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.OpenQuestsWorldsAssignmentScope;
import com.martelstudios.openquests.core.assignments.source.AssignmentSource;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsConnectSource;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsEnterWorldSource;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsOnDemandSource;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsScheduleSource;
import com.hypixel.hytale.assetstore.AssetExtraInfo;
import com.hypixel.hytale.codec.ExtraInfo;
import com.hypixel.hytale.codec.exception.CodecValidationException;
import com.hypixel.hytale.codec.util.RawJsonReader;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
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
        AssignmentSource.CODEC.register(OpenQuestsConnectSource.TYPE, OpenQuestsConnectSource.class, OpenQuestsConnectSource.CODEC);
        AssignmentPick.CODEC.register(OpenQuestsAllPick.TYPE, OpenQuestsAllPick.class, OpenQuestsAllPick.CODEC);
        AssignmentPick.CODEC.register(OpenQuestsOnePick.TYPE, OpenQuestsOnePick.class, OpenQuestsOnePick.CODEC);
    }

    @Test
    void anAssignmentReadsItsSource() throws IOException {
        ExtraInfo info = new ExtraInfo();

        assertInstanceOf(OpenQuestsConnectSource.class, decode("{\"Source\": { \"Type\": \"Connect\" }}", info).getSource());
        assertFalse(info.getValidationResults().hasFailed());
    }

    @Test
    void anAssignmentMayNameAQuestNotLoadedYet() throws IOException {
        ExtraInfo info = new ExtraInfo();

        OpenQuestAssignment assignment = decode("{\"Source\": { \"Type\": \"Connect\" }, \"QuestAssetIds\": [\"LoadsLater\"]}", info);

        assertArrayEquals(new String[]{"LoadsLater"}, assignment.getQuestAssetIds());
        assertFalse(info.getValidationResults().hasFailed());
    }

    @Test
    void anAssignmentFileWithoutASourceIsRefused() {
        var error = assertThrows(CodecValidationException.class, () -> decode("{\"QuestAssetIds\": [\"Q\"]}", new ExtraInfo()));

        assertTrue(error.getMessage().contains("Source is required in an assignment file"), error.getMessage());
    }

    @Test
    void aV5AssignmentNamesTheV6Fields() {
        String trigger = V5FieldsTest.refusal(() -> decode("{\"Trigger\": { \"Type\": \"PlayerConnect\" }, \"QuestAssetIds\": [\"Q\"]}", new ExtraInfo()));
        String repeat = V5FieldsTest.refusal(() -> decode("{\"Source\": { \"Type\": \"Connect\" }, \"Repeat\": { \"Type\": \"Once\" }}", new ExtraInfo()));

        assertTrue(trigger.contains("Trigger is now Source: see docs/migration-v6.md"), trigger);
        assertTrue(repeat.contains("Repeat is now Policy: see docs/migration-v6.md"), repeat);
    }

    @Test
    void aV5AssignmentIsRememberedForTheSaveMigration() throws IOException {
        // As the asset store loads: failures are gathered, then the asset is dropped
        var info = new AssetExtraInfo<>(new AssetExtraInfo.Data(OpenQuestAssignment.class, "OldWelcome", null));

        decode("{\"Trigger\": { \"Type\": \"PlayerConnect\" }}", info);

        assertTrue(OpenQuestAssignment.refusedAsV5().contains("OldWelcome"));
    }

    @Test
    void everyCopyOfTheDungeonIsEntered() {
        OpenQuestsEnterWorldSource source = new OpenQuestsEnterWorldSource("instance-Dungeons-Dungeon_Goblin-.*");

        assertTrue(source.matches(LAIR));
        assertFalse(new OpenQuestsEnterWorldSource("Dungeon_Goblin").matches(LAIR));
    }

    @Test
    void enteringAnyWorldCountsWithoutAPattern() {
        assertTrue(new OpenQuestsEnterWorldSource(null).matches(LAIR));
    }

    @Test
    void aQuestOfTheirOwnHandedOutOnceUnlessTheAssetSaysOtherwise() {
        OpenQuestAssignment assignment = new OpenQuestAssignment();

        assertInstanceOf(OpenQuestsPlayerAssignmentScope.class, assignment.getScope());
        assertEquals(PerOccasion.ONCE, assignment.getPolicy().getPerOccasion());
    }

    @Test
    void anAssignmentWithoutAPolicyTakesTheDefaults() throws IOException {
        OpenQuestsAssignmentPolicy policy = decode("{\"Source\": { \"Type\": \"Connect\" }}", new ExtraInfo()).getPolicy();

        assertEquals(PerOccasion.ONCE, policy.getPerOccasion());
        assertEquals(WhileRunning.STACK, policy.getWhileRunning());
        assertEquals(0, policy.getMax());
    }

    @Test
    void anAssignmentReadsItsPolicy() throws IOException {
        ExtraInfo info = new ExtraInfo();
        OpenQuestsAssignmentPolicy policy = decode("{\"Source\": { \"Type\": \"Connect\" }, \"Policy\": { \"PerOccasion\": \"EachTime\", \"WhileRunning\": \"Wait\", \"Max\": 2 }}", info).getPolicy();

        assertEquals(PerOccasion.EACH_TIME, policy.getPerOccasion());
        assertEquals(WhileRunning.WAIT, policy.getWhileRunning());
        assertEquals(2, policy.getMax());
        assertFalse(info.getValidationResults().hasFailed());
    }

    @Test
    void aWorldScopeTakesTheWorldEntered() {
        assertNull(assignment(new OpenQuestsEnterWorldSource("instance-Dungeons-Dungeon_Goblin-.*"), new OpenQuestsWorldAssignmentScope(null)).findInconsistency());
    }

    @Test
    void aWorldScopeNamesItsWorldsWhenTheSourceHasNone() {
        assertNotNull(assignment(new OpenQuestsConnectSource(), new OpenQuestsWorldAssignmentScope(null)).findInconsistency());
        assertNull(assignment(new OpenQuestsConnectSource(), new OpenQuestsWorldAssignmentScope("Arena_.*")).findInconsistency());
    }

    @Test
    void enteringOneWorldCanStartAQuestInOthers() {
        assertNull(assignment(new OpenQuestsEnterWorldSource("Hub"), new OpenQuestsWorldAssignmentScope("Arena_.*")).findInconsistency());
    }

    @Test
    void aGroupOfWorldsIsNamedByItsPatternOrByTheWorldsItsSourceHappensIn() {
        assertNull(assignment(new OpenQuestsEnterWorldSource("Arena_.*"), new OpenQuestsWorldsAssignmentScope(null)).findInconsistency());
        assertNull(assignment(new OpenQuestsScheduleSource("2026-10-04T00:00:00Z", "P1D"), new OpenQuestsWorldsAssignmentScope("Arena_.*")).findInconsistency());
        assertNotNull(assignment(new OpenQuestsScheduleSource("2026-10-04T00:00:00Z", "P1D"), new OpenQuestsWorldsAssignmentScope(null)).findInconsistency());
    }

    @Test
    void anItemOrAnAnswerSharesTheQuestInTheWorldItIsUsedIn() {
        assertNull(assignment(new OpenQuestsOnDemandSource(), new OpenQuestsWorldAssignmentScope(null)).findInconsistency());
        assertNull(assignment(new OpenQuestsOnDemandSource(), new OpenQuestsWorldsAssignmentScope(null)).findInconsistency());
    }

    @Test
    void theServerAndThePlayerNeedNoWorld() {
        assertNull(assignment(new OpenQuestsConnectSource(), new OpenQuestsUniverseAssignmentScope()).findInconsistency());
        assertNull(assignment(new OpenQuestsConnectSource(), new OpenQuestsPlayerAssignmentScope()).findInconsistency());
    }

    @Test
    void aMalformedPatternIsRefused() {
        assertNotNull(assignment(new OpenQuestsEnterWorldSource("instance-("), new OpenQuestsPlayerAssignmentScope()).findInconsistency());
        assertNotNull(assignment(new OpenQuestsEnterWorldSource(null), new OpenQuestsWorldAssignmentScope("instance-(")).findInconsistency());
    }

    @Test
    void anAssignmentHandsOutEveryQuestForSureUnlessTheAssetSaysOtherwise() throws IOException {
        OpenQuestAssignment assignment = decode("{\"Source\": { \"Type\": \"Connect\" }}", new ExtraInfo());

        assertInstanceOf(OpenQuestsAllPick.class, assignment.getPick());
        assertEquals(1, assignment.getChance());
        assertFalse(assignment.draws());
    }

    @Test
    void anAssignmentReadsItsPickAndChance() throws IOException {
        ExtraInfo info = new ExtraInfo();
        OpenQuestAssignment assignment = decode("{\"Source\": { \"Type\": \"Connect\" }, \"Pick\": { \"Type\": \"One\" }, \"Chance\": 0.25}", info);

        assertInstanceOf(OpenQuestsOnePick.class, assignment.getPick());
        OpenQuestsOnePick pick;
        try (var reader = RawJsonReader.fromBuffer("{\"Weights\": { \"Rare\": 0.5 }}".toCharArray())) {
            pick = OpenQuestsOnePick.CODEC.decodeJson(reader, info);
        }
        assertEquals(0.5, pick.weightOf("Rare"));
        assertEquals(1, pick.weightOf("Common"));
        assertEquals(0.25, assignment.getChance());
        assertTrue(assignment.draws());
        assertInstanceOf(OpenQuestsAllPick.class, decode("{\"Source\": { \"Type\": \"Connect\" }, \"Pick\": { \"Type\": \"All\" }}", info).getPick());
        assertFalse(info.getValidationResults().hasFailed());
    }

    @Test
    void aChanceOutsideZeroToOneIsRefused() {
        assertNotNull(drawing(new OpenQuestsAllPick(), 1.5).findInconsistency());
        assertNotNull(drawing(new OpenQuestsAllPick(), -0.1).findInconsistency());
        assertNull(drawing(new OpenQuestsAllPick(), 0).findInconsistency());
    }

    @Test
    void aWeightNotPositiveIsRefused() {
        assertNotNull(drawing(new OpenQuestsOnePick(Map.of("Common", 0.0)), 1).findInconsistency());
        assertNotNull(drawing(new OpenQuestsOnePick(Map.of("Common", -1.0)), 1).findInconsistency());
        assertNull(drawing(new OpenQuestsOnePick(Map.of("Common", 2.0)), 1).findInconsistency());
    }

    @Test
    void aWeightNamingAQuestNotListedIsRefused() {
        assertNotNull(drawing(new OpenQuestsOnePick(Map.of("Elsewhere", 1.0)), 1).findInconsistency());
    }

    @Test
    void anAssignmentOpensANewLineUnlessTheAssetSaysOtherwise() throws IOException {
        ExtraInfo info = new ExtraInfo();

        assertEquals(Line.NEW, decode("{\"Source\": { \"Type\": \"Connect\" }}", info).getLine());
        assertEquals(Line.CONTINUE, decode("{\"Source\": { \"Type\": \"Connect\" }, \"Line\": \"Continue\"}", info).getLine());
        assertFalse(info.getValidationResults().hasFailed());
    }

    @Test
    void aContinuationIsHandedToThePlayerPaid() {
        assertNull(continuing(new OpenQuestsPlayerAssignmentScope(), new OpenQuestsAssignmentPolicy()).findInconsistency());
    }

    @Test
    void aContinuationMayBeSharedTheWayItsChainIs() {
        assertNull(continuing(new OpenQuestsChainAssignmentScope(), new OpenQuestsAssignmentPolicy()).findInconsistency());
    }

    @Test
    void aNewLineHasNoChainToShare() {
        assertNotNull(assignment(new OpenQuestsConnectSource(), new OpenQuestsChainAssignmentScope()).findInconsistency());
    }

    @Test
    void aContinuationSharedOtherwiseThanItsChainIsRefused() {
        assertNotNull(continuing(new OpenQuestsUniverseAssignmentScope(), new OpenQuestsAssignmentPolicy()).findInconsistency());
        assertNotNull(continuing(new OpenQuestsWorldAssignmentScope("Arena_.*"), new OpenQuestsAssignmentPolicy()).findInconsistency());
    }

    @Test
    void aModScopeThatContinuesChainsIsAccepted() {
        AssignmentScope modScope = new AssignmentScope() {
            @Override public void reach(OpenQuestAssignment a, Occasion o, AssignmentTargets t) {}
            @Override public boolean continuesChains() { return true; }
        };
        assertNull(continuing(modScope, new OpenQuestsAssignmentPolicy()).findInconsistency());
    }

    @Test
    void aScopeSayingNothingContinuesNoChain() {
        AssignmentScope modScope = new AssignmentScope() {
            @Override public void reach(OpenQuestAssignment a, Occasion o, AssignmentTargets t) {}
        };
        assertFalse(modScope.continuesChains());
        assertFalse(modScope.sharesChain());
        assertNotNull(continuing(modScope, new OpenQuestsAssignmentPolicy()).findInconsistency());
    }

    @Test
    void aContinuationSayingWhatToDoWhileItsLineRunsIsRefused() throws IOException {
        assertNotNull(continuing(new OpenQuestsPlayerAssignmentScope(), new OpenQuestsAssignmentPolicy(PerOccasion.ONCE, WhileRunning.STACK, 0)).findInconsistency());
        assertNull(continuing(new OpenQuestsPlayerAssignmentScope(), decode("{\"Source\": { \"Type\": \"Connect\" }, \"Policy\": { \"Max\": 1 }}", new ExtraInfo()).getPolicy()).findInconsistency());
    }

    private static OpenQuestAssignment continuing(AssignmentScope scope, OpenQuestsAssignmentPolicy policy) {
        OpenQuestAssignment assignment = assignment(new OpenQuestsConnectSource(), scope);
        assignment.line = Line.CONTINUE;
        assignment.policy = policy;
        return assignment;
    }

    private static OpenQuestAssignment drawing(AssignmentPick pick, double chance) {
        OpenQuestAssignment assignment = assignment(new OpenQuestsConnectSource(), new OpenQuestsPlayerAssignmentScope());
        assignment.questAssetIds = new String[]{"Common", "Rare"};
        assignment.pick = pick;
        assignment.chance = chance;
        return assignment;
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
