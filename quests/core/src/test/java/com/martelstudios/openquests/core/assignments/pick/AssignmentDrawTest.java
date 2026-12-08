package com.martelstudios.openquests.core.assignments.pick;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AssignmentDrawTest {

    private static final List<String> QUESTS = List.of("Common", "Rare");

    private static final OnePick ONE = new OnePick(Map.of("Common", 3.0));

    @Test
    void theSameInputsDrawTheSame() {
        for (int draws = 0; draws < 50; draws++) {
            AssignmentDraw first = AssignmentDraw.seeded("bounty", "player:a", "connect", draws);
            AssignmentDraw second = AssignmentDraw.seeded("bounty", "player:a", "connect", draws);

            assertEquals(first.hits(0.5), second.hits(0.5));
            assertEquals(first.pick(QUESTS, ONE), second.pick(QUESTS, ONE));
        }
    }

    @Test
    void anotherDrawCountDrawsAnew() {
        assertNotEquals(sample(0), sample(1));
    }

    @Test
    void weightsAreRespected() {
        int common = 0;
        for (int draws = 0; draws < 10_000; draws++) {
            AssignmentDraw draw = AssignmentDraw.seeded("bounty", "player:a", "connect", draws);
            draw.hits(1);
            if (draw.pick(QUESTS, ONE).orElseThrow().equals("Common")) common++;
        }

        assertEquals(0.75, common / 10_000.0, 0.02);
    }

    @Test
    void aSureChanceAlwaysHitsAndNoChanceNever() {
        for (int draws = 0; draws < 100; draws++) {
            assertTrue(AssignmentDraw.seeded("bounty", "player:a", "connect", draws).hits(1));
            assertEquals(false, AssignmentDraw.seeded("bounty", "player:a", "connect", draws).hits(0));
        }
    }

    @Test
    void aSingleEligibleQuestIsAlwaysPicked() {
        for (int draws = 0; draws < 100; draws++) {
            assertEquals(Optional.of("Rare"), AssignmentDraw.seeded("bounty", "player:a", "connect", draws).pick(List.of("Rare"), ONE));
        }
    }

    @Test
    void nothingEligibleOrEveryQuestPicksNothing() {
        AssignmentDraw draw = AssignmentDraw.seeded("bounty", "player:a", "connect", 0);

        assertEquals(Optional.empty(), draw.pick(List.of(), ONE));
        assertEquals(Optional.empty(), draw.pick(QUESTS, new AllPick()));
    }

    private static List<Optional<String>> sample(int draws) {
        List<Optional<String>> picks = new ArrayList<>();
        for (int holder = 0; holder < 20; holder++) {
            picks.add(AssignmentDraw.seeded("bounty", "player:" + holder, "connect", draws).pick(QUESTS, ONE));
        }
        return picks;
    }
}
