package com.martelstudios.openquests.livingworldquests.constraints;

import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.livingworldquests.run.RunEnding;
import com.martelstudios.openquests.livingworldquests.run.RunIdentity;
import org.junit.jupiter.api.Test;

import static com.martelstudios.openquests.livingworldquests.constraints.RunQuestFixture.*;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RunQuestGateTest {

    private final RunQuestGate gate = new RunQuestGate();
    private final RunIdentity ownRun = new RunIdentity("Arena", 42);

    @Test
    void gateOpenWithoutConstraint() {
        assertTrue(gate.admits(quest(false, null), ownRun));
        assertTrue(gate.admits(quest(false, null), null));
    }

    @Test
    void gateAdmitsOwnRunOnly() {
        var quest = quest(true, ownRun);

        assertTrue(gate.admits(quest, ownRun));
        assertFalse(gate.admits(quest, new RunIdentity("Arena", 43)));
        assertFalse(gate.admits(quest, new RunIdentity("Elsewhere", 42)));
        assertFalse(gate.admits(quest, null));
        assertFalse(gate.admits(quest(true, null), ownRun));
    }

    @Test
    void gateReadsConstraintOnAncestor() {
        var child = quest(false, new RunIdentity("Arena", 43));
        child.parent = AbstractQuestProgression.Builder.of(new TestGroup(), "Parent").origin(origin(ownRun)).build();

        assertTrue(gate.admits(child, ownRun));
        assertFalse(gate.admits(child, new RunIdentity("Arena", 43)));
    }

    @Test
    void brokenRunCannotCreditAConstrainedQuest() {
        assertFalse(gate.admitsOutcome(quest(true, ownRun), outcome(ownRun, RunEnding.BROKEN)));
        assertTrue(gate.admitsOutcome(quest(false, null), outcome(ownRun, RunEnding.BROKEN)));
    }
}
