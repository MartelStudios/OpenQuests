package com.martelstudios.openquests.core.assignments.source;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScheduleSourceTest {

    private static final Instant FIRST = Instant.parse("2026-10-10T18:00:00Z");

    @Test
    void nothingIsDueBeforeTheFirstDate() {
        OpenQuestsScheduleSource weekly = new OpenQuestsScheduleSource("2026-10-10T18:00:00Z", "P7D");

        assertNull(weekly.currentPeriod(FIRST.minusSeconds(1)));
        assertEquals(Optional.empty(), weekly.occasionAt(FIRST.minusSeconds(1)));
    }

    @Test
    void aPeriodLastsUntilTheNextOneBegins() {
        OpenQuestsScheduleSource weekly = new OpenQuestsScheduleSource("2026-10-10T18:00:00Z", "P7D");

        assertEquals(FIRST, weekly.currentPeriod(FIRST));
        assertEquals(FIRST, weekly.currentPeriod(Instant.parse("2026-10-17T17:59:59Z")));
        assertEquals(Instant.parse("2026-10-17T18:00:00Z"), weekly.currentPeriod(Instant.parse("2026-10-17T18:00:00Z")));
    }

    @Test
    void anAbsenceOfMonthsLandsOnTheCurrentPeriodOnly() {
        OpenQuestsScheduleSource weekly = new OpenQuestsScheduleSource("2026-10-10T18:00:00Z", "P7D");

        assertEquals(Instant.parse("2026-12-05T18:00:00Z"), weekly.currentPeriod(Instant.parse("2026-12-10T09:00:00Z")));
    }

    @Test
    void aSingleDateLastsForGood() {
        OpenQuestsScheduleSource christmas = new OpenQuestsScheduleSource("2026-12-24T18:00:00+01:00", null);

        assertEquals(Instant.parse("2026-12-24T17:00:00Z"), christmas.currentPeriod(Instant.parse("2027-03-01T00:00:00Z")));
    }

    @Test
    void aPeriodConcernsNobodyInParticular() {
        OpenQuestsScheduleSource weekly = new OpenQuestsScheduleSource("2026-10-10T18:00:00Z", "P7D");

        var occasion = weekly.occasionAt(FIRST.plusSeconds(60)).orElseThrow();
        assertEquals("period:2026-10-10T18:00:00Z", occasion.keyFor(false));
        assertNull(occasion.getPlayerId());
    }

    @Test
    void malformedDatesAndDurationsAreRefused() {
        assertNotNull(new OpenQuestsScheduleSource("next saturday", null).findInconsistency());
        assertNotNull(new OpenQuestsScheduleSource("2026-10-10T18:00:00Z", "weekly").findInconsistency());
        assertNotNull(new OpenQuestsScheduleSource("2026-10-10T18:00:00Z", "PT0S").findInconsistency());
        assertNull(new OpenQuestsScheduleSource("2026-10-10T18:00:00Z", "PT12H").findInconsistency());
    }

    @Test
    void sourcesSayWhetherTheyAreInstant() {
        assertTrue(new OpenQuestsConnectSource().instant());
        assertTrue(new OpenQuestsEnterWorldSource(null).instant());
        assertFalse(new OpenQuestsScheduleSource("2026-11-30T00:00:00+01:00", "P7D").instant());
    }

    @Test
    void enterWorldHappensOnlyInMatchingWorlds() {
        var source = new OpenQuestsEnterWorldSource("Kweebec.*");

        assertTrue(source.matches("KweebecVillage"));
        assertFalse(source.matches("Temple"));
        assertTrue(source.placed());
    }
}
