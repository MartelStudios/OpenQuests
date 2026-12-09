package com.martelstudios.openquests.core.assignments.policy;

import com.martelstudios.openquests.core.models.AssignmentRecord;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static com.martelstudios.openquests.core.assignments.policy.Decision.HAND_OUT;
import static com.martelstudios.openquests.core.assignments.policy.Decision.REPLACE;
import static com.martelstudios.openquests.core.assignments.policy.Decision.SKIP;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class AssignmentPolicyTest {

    private static final String WEEK_ONE = "period:2026-10-10T18:00:00Z";
    private static final String WEEK_TWO = "period:2026-10-17T18:00:00Z";

    /** v5 {@code Once}, the default. */
    private static final OpenQuestsAssignmentPolicy ONCE = new OpenQuestsAssignmentPolicy();

    /** v5 {@code AfterEnd}. */
    private static final OpenQuestsAssignmentPolicy AFTER_END = new OpenQuestsAssignmentPolicy(PerOccasion.EACH_TIME, WhileRunning.WAIT, 0);

    /** v5 {@code Replace}. */
    private static final OpenQuestsAssignmentPolicy REPLACING = new OpenQuestsAssignmentPolicy(PerOccasion.EACH_TIME, WhileRunning.REPLACE, 0);

    @Test
    void theDefaultsAreOncePerOccasionStackingWithoutCap() {
        assertEquals(PerOccasion.ONCE, ONCE.getPerOccasion());
        assertEquals(WhileRunning.STACK, ONCE.getWhileRunning());
        assertEquals(0, ONCE.getMax());
    }

    @Test
    void onceOnAnInstantOccasionHandsItOutASingleTime() {
        assertEquals(HAND_OUT, ONCE.decide(history(null, "connect", false, false, false)));
        assertEquals(SKIP, ONCE.decide(history(handed(1, "connect"), "connect", false, true, false)));
        assertEquals(SKIP, ONCE.decide(history(handed(1, "connect"), "connect", false, true, true)));
    }

    @Test
    void onceOnALastingOccasionHandsEveryNewPeriodOutEvenWhileTheLastRuns() {
        assertEquals(HAND_OUT, ONCE.decide(history(handed(1, WEEK_ONE), WEEK_TWO, true, false, true)));
        assertEquals(SKIP, ONCE.decide(history(handed(1, WEEK_TWO), WEEK_TWO, true, true, false)));
    }

    @Test
    void afterEndOnAnInstantOccasionWaitsForTheLineToEnd() {
        assertEquals(SKIP, AFTER_END.decide(history(handed(1, "connect"), "connect", false, true, true)));
        assertEquals(HAND_OUT, AFTER_END.decide(history(handed(1, "connect"), "connect", false, true, false)));
    }

    @Test
    void afterEndOnALastingOccasionSkipsAPeriodWhileTheLineRuns() {
        assertEquals(SKIP, AFTER_END.decide(history(handed(1, WEEK_ONE), WEEK_TWO, true, false, true)));
        assertEquals(HAND_OUT, AFTER_END.decide(history(handed(1, WEEK_ONE), WEEK_TWO, true, false, false)));
    }

    @Test
    void afterEndHandsAPeriodOutOnceEvenWhenItsLineEndedEarly() {
        assertEquals(SKIP, AFTER_END.decide(history(handed(1, WEEK_ONE), WEEK_ONE, true, true, false)));
        assertEquals(HAND_OUT, AFTER_END.decide(history(handed(1, WEEK_ONE), WEEK_TWO, true, false, false)));
    }

    @Test
    void replaceOnALastingOccasionStartsAnewAndFailsWhatIsStillRunning() {
        assertEquals(REPLACE, REPLACING.decide(history(handed(1, WEEK_ONE), WEEK_TWO, true, false, true)));
        assertEquals(HAND_OUT, REPLACING.decide(history(handed(1, WEEK_ONE), WEEK_TWO, true, false, false)));
        assertEquals(SKIP, REPLACING.decide(history(handed(2, WEEK_TWO), WEEK_TWO, true, true, true)));
    }

    @Test
    void replaceOnAnInstantOccasionStartsAnewEachTime() {
        assertEquals(REPLACE, REPLACING.decide(history(handed(1, "connect"), "connect", false, true, true)));
        assertEquals(HAND_OUT, REPLACING.decide(history(handed(1, "connect"), "connect", false, true, false)));
    }

    @Test
    void eachTimeStackingOnAnInstantOccasionHandsOutWhileALineRuns() {
        OpenQuestsAssignmentPolicy stacking = new OpenQuestsAssignmentPolicy(PerOccasion.EACH_TIME, WhileRunning.STACK, 0);

        assertEquals(HAND_OUT, stacking.decide(history(handed(3, "use"), "use", false, true, true)));
    }

    @Test
    void aLastingPeriodSeenOnceIsSkippedUnderEachTime() {
        OpenQuestsAssignmentPolicy stacking = new OpenQuestsAssignmentPolicy(PerOccasion.EACH_TIME, WhileRunning.STACK, 0);

        assertEquals(SKIP, stacking.decide(history(handed(1, WEEK_ONE), WEEK_ONE, true, true, false)));
    }

    @Test
    void aLastingOccasionTheRecordMovedOnFromIsKnownByItsQuests() {
        assertEquals(SKIP, REPLACING.decide(history(handed(1, WEEK_TWO), WEEK_ONE, true, true, true)));
    }

    @Test
    void theCapStopsEveryPolicyOnEitherKindOfOccasion() {
        for (OpenQuestsAssignmentPolicy policy : List.of(capped(PerOccasion.ONCE, WhileRunning.STACK), capped(PerOccasion.EACH_TIME, WhileRunning.WAIT), capped(PerOccasion.EACH_TIME, WhileRunning.REPLACE), capped(PerOccasion.EACH_TIME, WhileRunning.STACK))) {
            assertEquals(SKIP, policy.decide(history(handed(7, "connect"), "enter@world:lair", false, false, false)));
            assertEquals(SKIP, policy.decide(history(handed(7, WEEK_ONE), WEEK_TWO, true, false, false)));
            assertEquals(HAND_OUT, policy.decide(history(handed(6, WEEK_ONE), WEEK_TWO, true, false, false)));
        }
    }

    @Test
    void aNegativeCapIsRefused() {
        assertNotNull(new OpenQuestsAssignmentPolicy(PerOccasion.EACH_TIME, WhileRunning.REPLACE, -1).findInconsistency());
        assertNull(ONCE.findInconsistency());
    }

    @Test
    void anOccasionHandedOutAlreadyIsSkippedWithoutReadingTheLine() {
        AtomicInteger reads = new AtomicInteger();
        AssignmentHistory history = new AssignmentHistory(handed(1, "connect"), "connect", false, () -> {
            reads.incrementAndGet();
            return new AssignmentHistory.Line(false, List.of());
        });

        assertEquals(SKIP, ONCE.decide(history));
        assertEquals(0, reads.get());
    }

    @Test
    void theLineIsReadOnceHoweverOftenItIsAskedFor() {
        AtomicInteger reads = new AtomicInteger();
        AssignmentHistory history = new AssignmentHistory(handed(1, WEEK_ONE), WEEK_TWO, true, () -> {
            reads.incrementAndGet();
            return new AssignmentHistory.Line(false, List.of(UUID.randomUUID()));
        });

        assertEquals(REPLACE, REPLACING.decide(history));
        assertEquals(1, history.getRunningLine().size());
        assertEquals(1, reads.get());
    }

    @Test
    void onceSpendsAnInstantOccasionDrawnAlready() {
        assertEquals(true, ONCE.isOccasionSpent(drawnHistory(handed(1, "connect"), "connect", false)));
    }

    @Test
    void eachTimeLeavesAnInstantOccasionOpen() {
        assertEquals(false, AFTER_END.isOccasionSpent(drawnHistory(handed(1, "connect"), "connect", false)));
    }

    @Test
    void eachTimeStillSpendsALastingOccasion() {
        assertEquals(true, AFTER_END.isOccasionSpent(drawnHistory(handed(1, WEEK_ONE), WEEK_ONE, true)));
    }

    @Test
    void anotherOccasionIsNotSpent() {
        assertEquals(false, ONCE.isOccasionSpent(drawnHistory(handed(1, "connect"), "enter", false)));
    }

    @Test
    void nothingDrawnSpendsNothing() {
        assertEquals(false, ONCE.isOccasionSpent(drawnHistory(null, "connect", false)));
    }

    /** The spent check runs before any line is read, so reading one fails the test. */
    private static AssignmentHistory drawnHistory(AssignmentRecord record, String occasion, boolean lasting) {
        return new AssignmentHistory(record, occasion, lasting, () -> { throw new AssertionError("line read"); });
    }

    private static OpenQuestsAssignmentPolicy capped(PerOccasion perOccasion, WhileRunning whileRunning) {
        return new OpenQuestsAssignmentPolicy(perOccasion, whileRunning, 7);
    }

    private static AssignmentRecord handed(int count, String occasion) {
        return new AssignmentRecord(count, 1790476800000L, occasion);
    }

    /**
     * @param openedOnOccasion whether a quest of the line was opened on this occasion
     * @param lineRunning whether a quest of the line still runs
     */
    private static AssignmentHistory history(AssignmentRecord record, String occasion, boolean lasting, boolean openedOnOccasion, boolean lineRunning) {
        List<UUID> running = lineRunning ? List.of(UUID.randomUUID()) : List.of();
        return new AssignmentHistory(record, occasion, lasting, () -> new AssignmentHistory.Line(openedOnOccasion, running));
    }
}
