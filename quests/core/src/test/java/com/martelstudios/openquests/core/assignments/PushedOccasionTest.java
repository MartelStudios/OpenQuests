package com.martelstudios.openquests.core.assignments;

import com.martelstudios.openquests.core.QuestHarness;
import com.martelstudios.openquests.core.assignments.trigger.AssignmentTrigger;
import com.martelstudios.openquests.core.assignments.trigger.PlayerConnectTrigger;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PushedOccasionTest {

    @Test
    void pushedOccasionIsTrackedWithEventKey() {
        var occasion = Occasion.pushed("lwe:42");
        assertTrue(occasion.isTracked());
        assertEquals("event:lwe:42", occasion.keyFor(false));
        assertEquals(occasion.keyFor(false), occasion.keyFor(true));
    }

    @Test
    void pushedKeyReadsBackOnlyPushedOccasions() {
        assertEquals(Optional.of("lwe:42:world"), Occasion.pushedKey(Occasion.pushed("lwe:42:world").keyFor(false)));
        assertEquals(Optional.empty(), Occasion.pushedKey("once"));
        assertEquals(Optional.empty(), Occasion.pushedKey("period:2026-11-27T00:00:00Z"));
        assertEquals(Optional.empty(), Occasion.pushedKey(null));
    }

    @Test
    void occurEvaluatesOnlyMatchingTriggerType() {
        var matching = assignment(new PushedTrigger(false));
        try (var harness = new QuestHarness()) {
            var service = new RecordingAssignments(harness, List.of(matching, assignment(new PlayerConnectTrigger())));
            service.occur(PushedTrigger.class, trigger -> Optional.of(Occasion.pushed("lwe:42")));
            assertEquals(List.of(matching), service.evaluated);
        }
    }

    @Test
    void occurSkipsEmptyOccasion() {
        try (var harness = new QuestHarness()) {
            var service = new RecordingAssignments(harness, List.of(assignment(new PushedTrigger(false))));
            service.occur(PushedTrigger.class, trigger -> Optional.empty());
            assertTrue(service.evaluated.isEmpty());
        }
    }

    @Test
    void occurContinuesAfterOneAssignmentThrows() {
        var matching = assignment(new PushedTrigger(false));
        try (var harness = new QuestHarness()) {
            var service = new RecordingAssignments(harness, List.of(assignment(new PushedTrigger(true)), matching));
            service.occur(PushedTrigger.class, trigger -> {
                if (trigger.broken) throw new IllegalStateException("Test failure");
                return Optional.of(Occasion.pushed("lwe:42"));
            });
            assertEquals(List.of(matching), service.evaluated);
        }
    }

    private static OpenQuestAssignment assignment(AssignmentTrigger trigger) {
        var assignment = new OpenQuestAssignment();
        assignment.trigger = trigger;
        return assignment;
    }

    private static final class PushedTrigger extends AssignmentTrigger {
        private final boolean broken;

        private PushedTrigger(boolean broken) {
            this.broken = broken;
        }
    }

    private static final class RecordingAssignments extends QuestAssignmentService {
        private final List<OpenQuestAssignment> assignments;
        private final List<OpenQuestAssignment> evaluated = new ArrayList<>();

        private RecordingAssignments(QuestHarness harness, List<OpenQuestAssignment> assignments) {
            super(harness.storage(), harness.services().getQuestProgressionService(), harness.services().getScopeServices(),
                harness.players(), harness.players().types(), harness.services().getQuestPlayerStateService(),
                harness.clock(), harness.scheduler());
            this.assignments = assignments;
        }

        @Override
        List<OpenQuestAssignment> assignments() {
            return assignments;
        }

        /** Captures assignment routing before scopes consult asset stores. */
        @Override
        public void evaluate(OpenQuestAssignment assignment, Occasion occasion) {
            evaluated.add(assignment);
        }
    }
}
