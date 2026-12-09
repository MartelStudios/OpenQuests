package com.martelstudios.openquests.core.assignments;

import com.martelstudios.openquests.core.QuestHarness;
import com.martelstudios.openquests.core.assignments.source.AssignmentSource;
import com.martelstudios.openquests.core.assignments.source.OpenQuestsConnectSource;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PushedOccasionTest {

    @Test
    void pushedKeyReadsBackOnlyPushedOccasions() {
        assertEquals(Optional.of("lwe:42:world"), Occasion.pushedKey(Occasion.pushed("lwe:42:world").keyFor(false)));
        assertEquals(Optional.empty(), Occasion.pushedKey("connect"));
        assertEquals(Optional.empty(), Occasion.pushedKey("period:2026-11-27T00:00:00Z"));
        assertEquals(Optional.empty(), Occasion.pushedKey(null));
    }

    @Test
    void occurEvaluatesOnlyMatchingSourceType() {
        var matching = assignment(new PushedSource(false));
        try (var harness = new QuestHarness()) {
            var service = new RecordingAssignments(harness, List.of(matching, assignment(new OpenQuestsConnectSource())));
            service.occur(PushedSource.class, source -> Optional.of(Occasion.pushed("lwe:42")));
            assertEquals(List.of(matching), service.evaluated);
        }
    }

    @Test
    void occurSkipsEmptyOccasion() {
        try (var harness = new QuestHarness()) {
            var service = new RecordingAssignments(harness, List.of(assignment(new PushedSource(false))));
            service.occur(PushedSource.class, source -> Optional.empty());
            assertTrue(service.evaluated.isEmpty());
        }
    }

    @Test
    void occurContinuesAfterOneAssignmentThrows() {
        var matching = assignment(new PushedSource(false));
        try (var harness = new QuestHarness()) {
            var service = new RecordingAssignments(harness, List.of(assignment(new PushedSource(true)), matching));
            service.occur(PushedSource.class, source -> {
                if (source.broken) throw new IllegalStateException("Test failure");
                return Optional.of(Occasion.pushed("lwe:42"));
            });
            assertEquals(List.of(matching), service.evaluated);
        }
    }

    private static OpenQuestAssignment assignment(AssignmentSource source) {
        var assignment = new OpenQuestAssignment();
        assignment.source = source;
        return assignment;
    }

    private static final class PushedSource extends AssignmentSource {
        private final boolean broken;

        private PushedSource(boolean broken) {
            this.broken = broken;
        }

        @Override
        public boolean instant() {
            return false;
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
