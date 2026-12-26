package com.martelstudios.openquests.extension.feedback;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OptionalOutcomeStageTest {

    @Test
    void followsTheAvailabilityOfThePreferredStage() {
        List<String> log = new ArrayList<>();
        AtomicBoolean available = new AtomicBoolean(true);
        OutcomeStage stage = new OptionalOutcomeStage(available::get, logging(log, "preferred"), logging(log, "fallback"));
        QuestOutcome outcome = TestOutcomes.outcome(TestPlayerRefs.create(), UUID.randomUUID(), "a", 1000, log);

        stage.submit(outcome);
        available.set(false);
        stage.submit(outcome);

        assertEquals(List.of("preferred", "fallback"), log);
    }

    private static OutcomeStage logging(List<String> log, String name) {
        return outcome -> {
            log.add(name);
            return Submission.OVER;
        };
    }
}
