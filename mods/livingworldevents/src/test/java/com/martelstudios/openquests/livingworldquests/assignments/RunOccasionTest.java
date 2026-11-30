package com.martelstudios.openquests.livingworldquests.assignments;

import com.martelstudios.openquests.core.assignments.Occasion;
import com.martelstudios.openquests.core.models.QuestOrigin;
import com.martelstudios.openquests.livingworldquests.run.RunIdentity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RunOccasionTest {

    @Test
    void keyRoundTrips() {
        var run = new RunIdentity("Arena:West", 42);
        var occasion = Occasion.pushed(RunOccasion.keyOf(run));

        assertEquals(run, RunOccasion.runOf(origin(occasion.keyFor(true))).orElseThrow());
    }

    @Test
    void equalTokensInDifferentWorldsHaveDifferentKeys() {
        assertNotEquals(RunOccasion.keyOf(new RunIdentity("Arena", 42)),
            RunOccasion.keyOf(new RunIdentity("Overworld", 42)));
    }

    @Test
    void foreignOccasionHasNoRun() {
        for (String key : new String[]{"once", "period:42", "world:42", "event:other:42", "event:lwe:bad:Arena"}) {
            assertTrue(RunOccasion.runOf(origin(key)).isEmpty());
        }
        assertTrue(RunOccasion.runOf(null).isEmpty());
    }

    private QuestOrigin origin(String key) {
        return new QuestOrigin("Assignment", "Quest", key);
    }
}
