package com.martelstudios.openquests.livingworldquests.conditions;

import com.martelstudios.openquests.livingworldquests.FakeLweSource;
import com.martelstudios.openquests.livingworldquests.run.EventInfo;
import com.martelstudios.openquests.livingworldquests.run.Forecast;
import com.martelstudios.openquests.livingworldquests.run.ForecastKind;
import com.martelstudios.openquests.livingworldquests.run.RunSnapshot;
import com.martelstudios.openquests.livingworldquests.run.RunSnapshot.StepKey;
import com.martelstudios.openquests.livingworldquests.run.RunStep;
import com.martelstudios.openquests.livingworldquests.spec.ForecastSpec;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LweConditionChecksTest {

    private final RunSnapshot horde = new RunSnapshot("Arena", "horde", "Horde", 42, "running", 0, null, List.of(),
        Map.of(new StepKey(RunStep.WAVE_SURVIVED, null), "4", new StepKey(RunStep.BOSS_DEAD, "warlord"), "true"), null);
    private final Forecast called = new Forecast("blood_moon", ForecastKind.CALLED, 1, "Tonight");
    private final List<EventInfo> events = List.of(new EventInfo("horde", "Horde", "night", true, List.of()),
        new EventInfo("blood_moon", "Blood Moon", "night", false, List.of()));
    private final FakeLweSource ready = new FakeLweSource(true, List.of(horde), events, Map.of("blood_moon", called));
    private final FakeLweSource unready = new FakeLweSource(false, List.of(horde), events, Map.of("blood_moon", called));

    @Test
    void runActiveMatchesEventInThePlayersWorld() {
        assertTrue(LweConditionChecks.runActive(ready, "Arena", "ALL", null, null, null));
        assertTrue(LweConditionChecks.runActive(ready, "Arena", "HORDE", null, null, null));
        assertFalse(LweConditionChecks.runActive(ready, "Arena", "blood_moon", null, null, null));
        assertFalse(LweConditionChecks.runActive(ready, "Elsewhere", "horde", null, null, null));
    }

    @Test
    void runActiveNarrowsByStepBossAndValue() {
        assertTrue(LweConditionChecks.runActive(ready, "Arena", "horde", RunStep.WAVE_SURVIVED, null, 4));
        assertFalse(LweConditionChecks.runActive(ready, "Arena", "horde", RunStep.WAVE_SURVIVED, null, 5));
        assertTrue(LweConditionChecks.runActive(ready, "Arena", "horde", RunStep.BOSS_DEAD, "warlord", null));
        assertFalse(LweConditionChecks.runActive(ready, "Arena", "horde", RunStep.BOSS_DEAD, "herald", null));
    }

    @Test
    void forecastMatchesKindsAndChance() {
        assertTrue(LweConditionChecks.forecast(ready, null, new ForecastSpec("blood_moon", Set.of(), null)));
        assertTrue(LweConditionChecks.forecast(ready, null, new ForecastSpec("blood_moon", Set.of(ForecastKind.CALLED), 0.5)));
        assertFalse(LweConditionChecks.forecast(ready, null, new ForecastSpec("blood_moon", Set.of(ForecastKind.CHANCE), null)));
        assertFalse(LweConditionChecks.forecast(ready, null, new ForecastSpec("horde", Set.of(), null)));
    }

    @Test
    void eventEnabledNeedsAKnownSwitchedOnEvent() {
        assertTrue(LweConditionChecks.eventEnabled(ready, "HORDE"));
        assertFalse(LweConditionChecks.eventEnabled(ready, "blood_moon"));
        assertFalse(LweConditionChecks.eventEnabled(ready, "unknown"));
        assertFalse(LweConditionChecks.eventEnabled(ready, null));
    }

    @Test
    void unreadyApiHoldsNothing() {
        assertFalse(LweConditionChecks.runActive(unready, "Arena", "ALL", null, null, null));
        assertFalse(LweConditionChecks.forecast(unready, null, new ForecastSpec("blood_moon", Set.of(), null)));
        assertFalse(LweConditionChecks.eventEnabled(unready, "horde"));
    }
}
