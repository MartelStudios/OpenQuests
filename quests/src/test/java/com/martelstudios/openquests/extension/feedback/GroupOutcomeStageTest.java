package com.martelstudios.openquests.extension.feedback;

import com.hypixel.hytale.server.core.universe.PlayerRef;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GroupOutcomeStageTest {

    private static final UUID TREE = UUID.randomUUID();
    private static final UUID BRANCH = UUID.randomUUID();
    private static final UUID LEAF = UUID.randomUUID();
    private static final UUID STEP = UUID.randomUUID();
    private static final UUID ALONE = UUID.randomUUID();
    private static final Map<UUID, List<UUID>> GROUPS = Map.of(LEAF, List.of(BRANCH, TREE), BRANCH, List.of(TREE), STEP, List.of(TREE));
    private static final Map<UUID, String> NAMES = Map.of(TREE, "tree", BRANCH, "branch", LEAF, "leaf", STEP, "step", ALONE, "alone");

    private final PlayerRef player = TestPlayerRefs.create();
    private final List<String> log = new ArrayList<>();
    private final Map<UUID, FakeSubmission> submitted = new HashMap<>();
    private final GroupOutcomeStage stage = new GroupOutcomeStage(outcome -> {
        FakeSubmission submission = new FakeSubmission(NAMES.get(outcome.questId()));
        submitted.put(outcome.questId(), submission);
        log.add("submit " + submission.name);
        return submission;
    }, id -> GROUPS.getOrDefault(id, List.of()));

    @Test
    void aGroupReplacesTheOutcomesOfItsStepsAtAnyDepth() {
        submit(LEAF);
        submit(STEP);
        submit(ALONE);
        submit(TREE);

        assertEquals(List.of("submit leaf", "submit step", "submit alone", "withdraw leaf", "withdraw step", "submit tree"), log);
    }

    @Test
    void aStepEndingWhileItsGroupIsAnnouncedIsLeftOut() {
        submit(TREE);

        assertTrue(submit(BRANCH).isDone());
        assertTrue(submit(LEAF).isDone());
        submit(ALONE);

        assertEquals(List.of("submit tree", "submit alone"), log);
    }

    @Test
    void anInnerGroupLeavesTheStepsBesideItAlone() {
        submit(STEP);
        submit(LEAF);
        submit(BRANCH);

        assertEquals(List.of("submit step", "submit leaf", "withdraw leaf", "submit branch"), log);
    }

    @Test
    void whatIsOverIsNotWithdrawn() {
        submit(STEP);
        submitted.get(STEP).done = true;
        submit(TREE);

        assertEquals(List.of("submit step", "submit tree"), log);
    }

    @Test
    void aGroupThatIsOverNoLongerHidesItsSteps() {
        submit(TREE);
        submitted.get(TREE).done = true;
        submit(STEP);

        assertEquals(List.of("submit tree", "submit step"), log);
    }

    @Test
    void stepsStayWhenTheirGroupIsNeverAnnounced() {
        submit(LEAF);
        submit(STEP);

        assertEquals(List.of("submit leaf", "submit step"), log);
    }

    @Test
    void eachPlayerHasTheirOwn() {
        PlayerRef other = TestPlayerRefs.create();
        submit(STEP);
        stage.submit(TestOutcomes.outcome(other, TREE, "tree", 1000, log));

        assertEquals(List.of("submit step", "submit tree"), log);
    }

    @Test
    void aPlayerWhoLeftIsForgotten() {
        submit(TREE);
        stage.forget(player.getUuid());
        submit(STEP);

        assertEquals(List.of("submit tree", "submit step"), log);
    }

    private Submission submit(UUID questId) {
        return stage.submit(TestOutcomes.outcome(player, questId, NAMES.get(questId), 1000, log));
    }

    private final class FakeSubmission implements Submission {
        private final String name;
        private boolean done;

        private FakeSubmission(String name) {
            this.name = name;
        }

        @Override
        public void withdraw() {
            log.add("withdraw " + name);
            done = true;
        }

        @Override
        public boolean isDone() {
            return done;
        }
    }
}
