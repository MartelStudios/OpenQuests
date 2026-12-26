package com.martelstudios.openquests.extension.feedback;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DirectOutcomeStageTest {

    @Test
    void playsAtOnceAndKeepsNothingToWithdraw() {
        List<String> log = new ArrayList<>();
        Submission submission = new DirectOutcomeStage().submit(TestOutcomes.outcome(TestPlayerRefs.create(), UUID.randomUUID(), "a", 1000, log));
        submission.withdraw();

        assertTrue(submission.isDone());
        assertEquals(List.of("show a", "sound a"), log);
    }
}
