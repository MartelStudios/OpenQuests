package com.martelstudios.openquests.livingworldquests.spec;

import com.martelstudios.openquests.livingworldquests.run.RunSnapshot;
import com.martelstudios.openquests.livingworldquests.run.RunStep;
import com.martelstudios.openquests.livingworldquests.run.RunStepReached;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpecsTest {

    private final RunSnapshot run = new RunSnapshot("Arena", "test_event", "Test", 42, "running", 0,
        null, List.of(), Map.of(), null);

    @Test
    void allMatchesAnyEvent() {
        assertTrue(new EventSpec("aLl").test(run));
        assertTrue(new EventSpec(null).test(run));
        assertFalse(new EventSpec("other").test(run));
    }

    @Test
    void eventIdIgnoresCase() {
        assertTrue(new EventSpec("TEST_EVENT").test(run));
    }

    @Test
    void stepMinValueComparesNumbers() {
        var spec = new StepSpec(RunStep.WAVE_SURVIVED, null, 4, null);
        assertTrue(spec.test(wave("4")));
        assertFalse(spec.test(wave("3")));
    }

    @Test
    void stepMinValueIgnoresNonNumbers() {
        var spec = new StepSpec(RunStep.WAVE_SURVIVED, null, 4, null);
        assertFalse(spec.test(wave("true")));
        assertFalse(spec.test(wave("won")));
        assertFalse(spec.test(wave(null)));
    }

    @Test
    void stepValueMatchesWordIgnoringCase() {
        assertTrue(new StepSpec(RunStep.RESULT, null, null, "WON")
            .test(new RunStepReached(run, RunStep.RESULT, null, "won", null)));
    }

    @Test
    void stepNullValueNeverMatches() {
        assertFalse(new StepSpec(RunStep.WAVE_SURVIVED, null, null, null).test(wave(null)));
    }

    @Test
    void bossStepFiltersByBossId() {
        var spec = new StepSpec(RunStep.BOSS_DEAD, "Herald", null, null);
        assertTrue(spec.test(new RunStepReached(run, RunStep.BOSS_DEAD, "herald", "true", null)));
        assertFalse(spec.test(new RunStepReached(run, RunStep.BOSS_DEAD, "tyrant", "true", null)));
        assertFalse(spec.test(new RunStepReached(run, RunStep.BOSS_DEAD, null, "true", null)));
    }

    @Test
    void bossMadeStopsHoldingOnceThatBossDies() {
        var made = new RunSnapshot.StepKey(RunStep.BOSS_MADE, "champion");
        var dead = new RunSnapshot.StepKey(RunStep.BOSS_DEAD, "champion");
        var herald = new RunSnapshot.StepKey(RunStep.BOSS_MADE, "herald");
        var slain = new RunSnapshot("Arena", "test_event", "Test", 42, "running", 0, null, List.of(),
            Map.of(made, "true", dead, "true", herald, "true"), null);

        assertFalse(new StepSpec(RunStep.BOSS_MADE, "champion", null, null).heldBy(slain));
        assertTrue(new StepSpec(RunStep.BOSS_DEAD, "champion", null, null).heldBy(slain));
        assertTrue(new StepSpec(RunStep.BOSS_MADE, "ALL", null, null).heldBy(slain));
    }

    private RunStepReached wave(String value) {
        return new RunStepReached(run, RunStep.WAVE_SURVIVED, null, value, null);
    }
}
