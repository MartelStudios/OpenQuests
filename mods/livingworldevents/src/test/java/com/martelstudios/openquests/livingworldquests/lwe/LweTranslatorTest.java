package com.martelstudios.openquests.livingworldquests.lwe;

import com.martelstudios.openquests.livingworldquests.run.ForecastKind;
import com.martelstudios.openquests.livingworldquests.run.PlayerActionKind;
import com.martelstudios.openquests.livingworldquests.run.RunEnding;
import com.martelstudios.openquests.livingworldquests.run.RunSnapshot;
import com.martelstudios.openquests.livingworldquests.run.RunSnapshot.StepKey;
import com.martelstudios.openquests.livingworldquests.run.RunStep;
import dev.noeking.livingworld.api.Ending;
import dev.noeking.livingworld.api.LweForecast;
import dev.noeking.livingworld.api.LweForecastChangedEvent;
import dev.noeking.livingworld.api.LwePlayerActionEvent;
import dev.noeking.livingworld.api.LweRun;
import dev.noeking.livingworld.api.LweRunEndedEvent;
import dev.noeking.livingworld.api.LweRunStepEvent;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class LweTranslatorTest {

    private final UUID player = UUID.randomUUID();
    private final LweTranslator translator = new LweTranslator();
    private final LweRun run = new LweRun("Arena", "test_event", "Test Event", 42, "ending", 3.5,
        new double[]{1, 2, 3}, List.of(player), Map.of("stage", "5"), "won");

    @Test
    void translatesRunEndedWithAllFields() {
        var outcome = translator.outcome(new LweRunEndedEvent(run, Ending.SUCCESS, "CLEARED", "won", 5));
        var snapshot = outcome.run();

        assertEquals("Arena", snapshot.world());
        assertEquals("test_event", snapshot.eventId());
        assertEquals("Test Event", snapshot.eventName());
        assertEquals(42, snapshot.token());
        assertEquals("ending", snapshot.phase());
        assertEquals(3.5, snapshot.secondsIn());
        assertArrayEquals(new double[]{1, 2, 3}, snapshot.position());
        assertEquals(List.of(player), snapshot.participants());
        assertEquals(Map.of(new StepKey(RunStep.STAGE, null), "5"), snapshot.steps());
        assertEquals("won", snapshot.result());
        assertEquals(RunEnding.SUCCESS, outcome.ending().orElseThrow());
        assertEquals("CLEARED", outcome.reason());
        assertEquals("won", outcome.result());
        assertEquals(5, outcome.stage());
    }

    @Test
    void unknownEndingIsEmptyWithRawReasonKept() {
        var outcome = translator.outcome(run, "NEW_ENDING", "NEW_REASON", null, 0);
        assertTrue(outcome.ending().isEmpty());
        assertEquals("NEW_REASON", outcome.reason());
    }

    @Test
    void bossStepCarriesBossId() {
        var step = translator.step(new LweRunStepEvent(run, "boss.herald.dead", "true", null)).orElseThrow();
        assertEquals(RunStep.BOSS_DEAD, step.step());
        assertEquals("herald", step.bossId());
    }

    @Test
    void firstBossStepHasNoBossId() {
        var step = translator.step(new LweRunStepEvent(run, "boss.dead", "true", null)).orElseThrow();
        assertEquals(RunStep.BOSS_DEAD, step.step());
        assertNull(step.bossId());
    }

    @Test
    void unknownStepIsDropped() {
        assertTrue(translator.step(new LweRunStepEvent(run, "future.step", "true", null)).isEmpty());
    }

    @Test
    void snapshotPreservesGenericAndNamedBossStepsAndDropsUnknownSteps() {
        var active = new LweRun("Arena", "test_event", "Test Event", 42, "running", 0, null,
            List.of(player), Map.of("boss.dead", "true", "boss.herald.made", "true", "boss.herald.dead", "true",
                "future.step", "true"), null);

        assertEquals(Map.of(new StepKey(RunStep.BOSS_DEAD, null), "true",
            new StepKey(RunStep.BOSS_MADE, "herald"), "true",
            new StepKey(RunStep.BOSS_DEAD, "herald"), "true"), translator.run(active).steps());
    }

    @Test
    void translatesKnownPlayerAction() {
        var action = translator.action(new LwePlayerActionEvent(run, "point.sealed", player, Map.of())).orElseThrow();
        assertEquals(PlayerActionKind.POINT_SEALED, action.action());
        assertEquals(player, action.player());
    }

    @Test
    void unknownActionIsDropped() {
        assertTrue(translator.action(new LwePlayerActionEvent(run, "future.action", player, Map.of())).isEmpty());
    }

    @Test
    void nullPositionStaysNull() {
        assertNull(translator.run(new LweRun("Arena", "test_event", "Test Event", 1, "starting", 0, null,
            List.of(), Map.of(), null)).position());
    }

    @Test
    void collectionsAreImmutableCopies() {
        var players = new ArrayList<>(List.of(player));
        var steps = new HashMap<>(Map.of(new StepKey(RunStep.STAGE, null), "5"));
        double[] position = {1, 2, 3};
        var snapshot = new RunSnapshot("Arena", "test_event", "Test Event", 1,
            "running", 0, position, players, steps, null);

        players.clear();
        steps.clear();
        position[0] = 20;
        snapshot.position()[0] = 30;

        assertEquals(List.of(player), snapshot.participants());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.participants().clear());
        assertEquals(Map.of(new StepKey(RunStep.STAGE, null), "5"), snapshot.steps());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.steps().clear());
        assertArrayEquals(new double[]{1, 2, 3}, snapshot.position());
    }

    @Test
    void forecastKindIsTyped() {
        var forecast = translator.forecast(new LweForecast("test_event", "own_gap", Double.NaN, "Resting")).orElseThrow();
        assertEquals(ForecastKind.OWN_GAP, forecast.kind());
        assertEquals("Resting", forecast.line());
    }

    @Test
    void unknownForecastKindIsEmpty() {
        assertTrue(translator.forecast(new LweForecast("test_event", "new_kind", 0, "")).isEmpty());
        assertTrue(translator.forecast(null).isEmpty());
    }

    @Test
    void forecastChangeKeepsKnownPrevious() {
        var change = translator.forecastChange(new LweForecastChangedEvent("Arena",
            new LweForecast("test_event", "called", 1, "Tonight"), new LweForecast("test_event", "new_kind", 0, ""))).orElseThrow();
        assertEquals(ForecastKind.CALLED, change.forecast().kind());
        assertNull(change.previous());
    }
}
