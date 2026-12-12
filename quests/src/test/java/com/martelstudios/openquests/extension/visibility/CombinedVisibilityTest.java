package com.martelstudios.openquests.extension.visibility;

import com.martelstudios.openquests.core.TestQuestAsset;
import com.martelstudios.openquests.core.models.QuestVisibility;
import com.martelstudios.openquests.core.persistence.CodecJson;
import com.martelstudios.openquests.core.time.Period;
import com.martelstudios.openquests.extension.constraints.time.OpenQuestsPeriodConstraint;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static com.martelstudios.openquests.extension.constraints.ConstraintFixtures.decode;
import static com.martelstudios.openquests.extension.constraints.ConstraintFixtures.questStartedAt;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CombinedVisibilityTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");

    private static final String WINTER = "{\"Repeat\": \"Yearly\", \"From\": \"12-01\", \"To\": \"01-05\"}";

    @Test
    void allNeedsEveryEntry() {
        QuestVisibility visibility = new AllVisibility(QuestVisibility.WHEN_STARTED, new PeriodVisibility(period(WINTER), clock("2026-12-20T12:00")));

        assertFalse(visibility.isReachedBy(null));
        assertTrue(visibility.isReachedBy(questStartedAt(at("2026-12-19T10:00"))));
    }

    @Test
    void allReadsBuiltInNames() {
        AllVisibility visibility = CodecJson.decode(AllVisibility.CODEC, "{\"Of\": [\"WhenStarted\", \"Always\"]}", "visibility");

        assertNotNull(visibility);
        assertFalse(visibility.isReachedBy(null));
    }

    @Test
    void aRunFromLastYearStaysHidden() {
        PeriodVisibility visibility = new PeriodVisibility(period(WINTER), clock("2026-12-20T12:00"));

        assertFalse(visibility.isReachedBy(questStartedAt(at("2025-12-20T12:00"))));
    }

    @Test
    void hiddenOnceThePeriodIsOver() {
        PeriodVisibility visibility = new PeriodVisibility(period(WINTER), clock("2027-01-06T12:00"));

        assertFalse(visibility.isReachedBy(questStartedAt(at("2026-12-20T12:00"))));
        assertFalse(visibility.isReachedByOutcome(null));
        assertFalse(visibility.isReachedByNext());
    }

    @Test
    void ownDatesDivergeFromTheConstraint() {
        TestQuestAsset asset = winterAsset();
        PeriodVisibility visibility = new PeriodVisibility(period("{\"Repeat\": \"Yearly\", \"From\": \"11-20\", \"To\": \"01-05\"}"), clock("2026-11-25T12:00"));

        assertTrue(visibility.forAsset(asset).isReachedBy(null));
    }

    @Test
    void borrowsTheConstraintPeriod() {
        TestQuestAsset asset = winterAsset();

        assertTrue(new PeriodVisibility(null, clock("2026-12-20T12:00")).forAsset(asset).isReachedBy(null));
        assertFalse(new PeriodVisibility(null, clock("2027-02-01T12:00")).forAsset(asset).isReachedBy(null));
    }

    @Test
    void refusedWithoutAnyPeriod() {
        assertNotNull(new PeriodVisibility(null, clock("2026-12-20T12:00")).validate(new TestQuestAsset()));
        assertNull(new PeriodVisibility(null, clock("2026-12-20T12:00")).validate(winterAsset()));
        assertNotNull(new AllVisibility(QuestVisibility.WHEN_STARTED, new PeriodVisibility(null, clock("2026-12-20T12:00"))).validate(new TestQuestAsset()));
    }

    private static TestQuestAsset winterAsset() {
        return new TestQuestAsset(decode(OpenQuestsPeriodConstraint.CODEC, "{\"Period\": " + WINTER + "}"));
    }

    private static Period period(String json) {
        Period period = CodecJson.decode(Period.CODEC, json, "period");
        assertNotNull(period);
        return period;
    }

    private static Clock clock(String local) {
        return Clock.fixed(at(local), PARIS);
    }

    private static Instant at(String local) {
        return LocalDateTime.parse(local).atZone(PARIS).toInstant();
    }
}
