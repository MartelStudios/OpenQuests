package com.martelstudios.openquests.core.time;

import com.martelstudios.openquests.core.persistence.CodecJson;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PeriodTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");

    @Test
    void yearlyWrapsOverNewYear() {
        Period winter = period("Yearly", "12-01", "01-05");

        assertTrue(winter.contains(at("2026-12-01T00:00"), PARIS));
        assertTrue(winter.contains(at("2026-12-31T12:00"), PARIS));
        assertTrue(winter.contains(at("2027-01-05T23:59"), PARIS));
        assertFalse(winter.contains(at("2026-11-30T23:59"), PARIS));
        assertFalse(winter.contains(at("2027-01-06T00:00"), PARIS));
    }

    @Test
    void yearlyOccurrenceBounds() {
        Period.Occurrence occurrence = period("Yearly", "12-01", "01-05").occurrenceAt(at("2027-01-03T10:00"), PARIS);

        assertNotNull(occurrence);
        assertEquals(at("2026-12-01T00:00"), occurrence.start());
        assertEquals(at("2027-01-06T00:00"), occurrence.end());
    }

    @Test
    void monthlyClampsMissingDays() {
        Period period = period("Monthly", "31", "2");

        assertTrue(period.contains(at("2027-04-30T08:00"), PARIS));
        assertTrue(period.contains(at("2027-05-02T23:00"), PARIS));
        assertFalse(period.contains(at("2027-04-29T23:00"), PARIS));
    }

    @Test
    void leapDayClampsToFebruary28() {
        Period.Occurrence occurrence = period("Yearly", "02-29", "03-01").occurrenceAt(at("2027-02-28T12:00"), PARIS);

        assertNotNull(occurrence);
        assertEquals(at("2027-02-28T00:00"), occurrence.start());
    }

    @Test
    void weeklyWrapsOverSunday() {
        Period period = period("Weekly", "Sunday", "tuesday");

        assertTrue(period.contains(at("2026-12-14T12:00"), PARIS));
        assertFalse(period.contains(at("2026-12-16T12:00"), PARIS));
    }

    @Test
    void noneIsOneAbsoluteWindow() {
        Period period = period("None", "2026-12-19", "2027-01-05");

        assertTrue(period.contains(at("2027-01-05T23:59"), PARIS));
        assertFalse(period.contains(at("2027-12-20T12:00"), PARIS));
    }

    @Test
    void aFromNotMatchingRepeatDoesNotDecode() {
        assertNull(CodecJson.decode(Period.CODEC, "{\"Repeat\":\"Yearly\",\"From\":\"1\",\"To\":\"3\"}", "period"));
    }

    private static Period period(String repeat, String from, String to) {
        Period period = CodecJson.decode(Period.CODEC, "{\"Repeat\":\"" + repeat + "\",\"From\":\"" + from + "\",\"To\":\"" + to + "\"}", "period");
        assertNotNull(period);
        return period;
    }

    private static java.time.Instant at(String local) {
        return LocalDateTime.parse(local).atZone(PARIS).toInstant();
    }
}
