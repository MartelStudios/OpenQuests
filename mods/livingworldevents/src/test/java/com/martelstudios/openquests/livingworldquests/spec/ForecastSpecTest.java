package com.martelstudios.openquests.livingworldquests.spec;

import com.martelstudios.openquests.livingworldquests.run.Forecast;
import com.martelstudios.openquests.livingworldquests.run.ForecastKind;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForecastSpecTest {

    private final Forecast chance = new Forecast("blood_moon", ForecastKind.CHANCE, 0.25, "Next night: 25% chance");

    @Test
    void emptyKindsMatchAnyKindOfThatEvent() {
        assertTrue(new ForecastSpec("BLOOD_MOON", Set.of(), null).test(chance));
        assertFalse(new ForecastSpec("other", Set.of(), null).test(chance));
    }

    @Test
    void kindsNarrowTheOutlook() {
        assertTrue(new ForecastSpec("blood_moon", Set.of(ForecastKind.CHANCE, ForecastKind.CALLED), null).test(chance));
        assertFalse(new ForecastSpec("blood_moon", Set.of(ForecastKind.CALLED), null).test(chance));
    }

    @Test
    void minChanceIsInclusiveAndFailsNaN() {
        assertTrue(new ForecastSpec("blood_moon", Set.of(), 0.25).test(chance));
        assertFalse(new ForecastSpec("blood_moon", Set.of(), 0.3).test(chance));
        assertFalse(new ForecastSpec("blood_moon", Set.of(), 0.0)
            .test(new Forecast("blood_moon", ForecastKind.CALM, Double.NaN, "")));
    }

    @Test
    void missingForecastNeverMatches() {
        assertFalse(new ForecastSpec(AnyValue.ALL, Set.of(), null).test(null));
    }
}
