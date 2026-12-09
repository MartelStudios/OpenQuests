package com.martelstudios.openquests.core.assignments.pick;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AssignmentDrawTest {

    private static final List<String> QUESTS = List.of("Common", "Rare");

    private static final OpenQuestsOnePick ONE = new OpenQuestsOnePick(Map.of("Common", 3.0));

    @Test
    void theSameInputsDrawTheSame() {
        for (int draws = 0; draws < 50; draws++) {
            AssignmentDraw first = AssignmentDraw.seeded("bounty", "player:a", "connect", draws);
            AssignmentDraw second = AssignmentDraw.seeded("bounty", "player:a", "connect", draws);

            assertEquals(first.hits(0.5), second.hits(0.5));
            assertEquals(ONE.choose(QUESTS, first), ONE.choose(QUESTS, second));
        }
    }

    @Test
    void aSeededDrawPicksWhatItPickedBefore() {
        List<String> expected = List.of("Common", "Rare", "Common", "Rare", "Common", "Rare", "Common", "Common", "Common", "Common",
                                         "Common", "Common", "Common", "Common", "Common", "Rare", "Common", "Common", "Common", "Common");
        for (int draws = 0; draws < 20; draws++) {
            AssignmentDraw draw = AssignmentDraw.seeded("bounty", "player:a", "connect", draws);
            draw.hits(1);
            assertEquals(List.of(expected.get(draws)), ONE.choose(QUESTS, draw));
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
            if (ONE.choose(QUESTS, draw).equals(List.of("Common"))) common++;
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
            assertEquals(List.of("Rare"), ONE.choose(List.of("Rare"), AssignmentDraw.seeded("bounty", "player:a", "connect", draws)));
        }
    }

    @Test
    void nothingEligibleChoosesNothing() {
        assertEquals(List.of(), ONE.choose(List.of(), AssignmentDraw.seeded("bounty", "player:a", "connect", 0)));
    }

    @Test
    void everyQuestIsChosenWithoutDrawing() {
        AssignmentDraw used = AssignmentDraw.seeded("bounty", "player:a", "connect", 0);
        AssignmentDraw fresh = AssignmentDraw.seeded("bounty", "player:a", "connect", 0);

        assertEquals(QUESTS, new OpenQuestsAllPick().choose(QUESTS, used));
        assertEquals(fresh.nextDouble(), used.nextDouble());
    }

    private static List<List<String>> sample(int draws) {
        List<List<String>> picks = new ArrayList<>();
        for (int holder = 0; holder < 20; holder++) {
            picks.add(ONE.choose(QUESTS, AssignmentDraw.seeded("bounty", "player:" + holder, "connect", draws)));
        }
        return picks;
    }
}
