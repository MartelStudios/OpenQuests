package com.martelstudios.openquests.core.assignments;

import com.martelstudios.openquests.core.assignments.pick.AllPick;
import com.martelstudios.openquests.core.assignments.pick.AssignmentPick;
import com.martelstudios.openquests.core.assignments.pick.OnePick;
import com.martelstudios.openquests.core.assignments.policy.AssignmentPolicy;
import com.martelstudios.openquests.core.assignments.policy.PerOccasion;
import com.martelstudios.openquests.core.assignments.policy.WhileRunning;
import com.martelstudios.openquests.core.assignments.scope.AssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.ChainAssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.PlayerAssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.UniverseAssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.WorldAssignmentScope;
import com.martelstudios.openquests.core.assignments.scope.WorldsAssignmentScope;
import com.martelstudios.openquests.core.assignments.source.AssignmentSource;
import com.martelstudios.openquests.core.assignments.source.ConnectSource;
import com.martelstudios.openquests.core.assignments.source.EnterWorldSource;
import com.martelstudios.openquests.core.assignments.source.OnDemandSource;
import com.martelstudios.openquests.core.assignments.source.ScheduleSource;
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
        AssignmentSource.CODEC.register(ConnectSource.TYPE, ConnectSource.class, ConnectSource.CODEC);
        AssignmentPick.CODEC.register(AllPick.TYPE, AllPick.class, AllPick.CODEC);
        AssignmentPick.CODEC.register(OnePick.TYPE, OnePick.class, OnePick.CODEC);
    }

    @Test
    void anAssignmentReadsItsSource() throws IOException {
        ExtraInfo info = new ExtraInfo();

        assertInstanceOf(ConnectSource.class, decode("{\"Source\": { \"Type\": \"Connect\" }}", info).getSource());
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
    void anItemOrAnAnswerSharesTheQuestInTheWorldItIsUsedIn() {
        assertNull(assignment(new OnDemandSource(), new WorldAssignmentScope(null)).findInconsistency());
        assertNull(assignment(new OnDemandSource(), new WorldsAssignmentScope(null)).findInconsistency());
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

    @Test
    void anAssignmentHandsOutEveryQuestForSureUnlessTheAssetSaysOtherwise() throws IOException {
        OpenQuestAssignment assignment = decode("{\"Source\": { \"Type\": \"Connect\" }}", new ExtraInfo());

        assertInstanceOf(AllPick.class, assignment.getPick());
        assertEquals(1, assignment.getChance());
        assertFalse(assignment.draws());
    }

    @Test
    void anAssignmentReadsItsPickAndChance() throws IOException {
        ExtraInfo info = new ExtraInfo();
        OpenQuestAssignment assignment = decode("{\"Source\": { \"Type\": \"Connect\" }, \"Pick\": { \"Type\": \"One\" }, \"Chance\": 0.25}", info);

        assertInstanceOf(OnePick.class, assignment.getPick());
        OnePick pick;
        try (var reader = RawJsonReader.fromBuffer("{\"Weights\": { \"Rare\": 0.5 }}".toCharArray())) {
            pick = OnePick.CODEC.decodeJson(reader, info);
        }
        assertEquals(0.5, pick.weightOf("Rare"));
        assertEquals(1, pick.weightOf("Common"));
        assertEquals(0.25, assignment.getChance());
        assertTrue(assignment.draws());
        assertInstanceOf(AllPick.class, decode("{\"Source\": { \"Type\": \"Connect\" }, \"Pick\": { \"Type\": \"All\" }}", info).getPick());
        assertFalse(info.getValidationResults().hasFailed());
    }

    @Test
    void aChanceOutsideZeroToOneIsRefused() {
        assertNotNull(drawing(new AllPick(), 1.5).findInconsistency());
        assertNotNull(drawing(new AllPick(), -0.1).findInconsistency());
        assertNull(drawing(new AllPick(), 0).findInconsistency());
    }

    @Test
    void aWeightNotPositiveIsRefused() {
        assertNotNull(drawing(new OnePick(Map.of("Common", 0.0)), 1).findInconsistency());
        assertNotNull(drawing(new OnePick(Map.of("Common", -1.0)), 1).findInconsistency());
        assertNull(drawing(new OnePick(Map.of("Common", 2.0)), 1).findInconsistency());
    }

    @Test
    void aWeightNamingAQuestNotListedIsRefused() {
        assertNotNull(drawing(new OnePick(Map.of("Elsewhere", 1.0)), 1).findInconsistency());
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
        assertNull(continuing(new PlayerAssignmentScope(), new AssignmentPolicy()).findInconsistency());
    }

    @Test
    void aContinuationMayBeSharedTheWayItsChainIs() {
        assertNull(continuing(new ChainAssignmentScope(), new AssignmentPolicy()).findInconsistency());
    }

    @Test
    void aNewLineHasNoChainToShare() {
        assertNotNull(assignment(new ConnectSource(), new ChainAssignmentScope()).findInconsistency());
    }

    @Test
    void aContinuationSharedOtherwiseThanItsChainIsRefused() {
        assertNotNull(continuing(new UniverseAssignmentScope(), new AssignmentPolicy()).findInconsistency());
        assertNotNull(continuing(new WorldAssignmentScope("Arena_.*"), new AssignmentPolicy()).findInconsistency());
    }

    @Test
    void aModScopeThatContinuesChainsIsAccepted() {
        AssignmentScope modScope = new AssignmentScope() {
            @Override public void reach(OpenQuestAssignment a, Occasion o, AssignmentTargets t) {}
            @Override public boolean continuesChains() { return true; }
        };
        assertNull(continuing(modScope, new AssignmentPolicy()).findInconsistency());
    }

    @Test
    void aScopeSayingNothingContinuesNoChain() {
        AssignmentScope modScope = new AssignmentScope() {
            @Override public void reach(OpenQuestAssignment a, Occasion o, AssignmentTargets t) {}
        };
        assertFalse(modScope.continuesChains());
        assertFalse(modScope.sharesChain());
        assertNotNull(continuing(modScope, new AssignmentPolicy()).findInconsistency());
    }

    @Test
    void aContinuationSayingWhatToDoWhileItsLineRunsIsRefused() throws IOException {
        assertNotNull(continuing(new PlayerAssignmentScope(), new AssignmentPolicy(PerOccasion.ONCE, WhileRunning.STACK, 0)).findInconsistency());
        assertNull(continuing(new PlayerAssignmentScope(), decode("{\"Source\": { \"Type\": \"Connect\" }, \"Policy\": { \"Max\": 1 }}", new ExtraInfo()).getPolicy()).findInconsistency());
    }

    private static OpenQuestAssignment continuing(AssignmentScope scope, AssignmentPolicy policy) {
        OpenQuestAssignment assignment = assignment(new ConnectSource(), scope);
        assignment.line = Line.CONTINUE;
        assignment.policy = policy;
        return assignment;
    }

    private static OpenQuestAssignment drawing(AssignmentPick pick, double chance) {
        OpenQuestAssignment assignment = assignment(new ConnectSource(), new PlayerAssignmentScope());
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
