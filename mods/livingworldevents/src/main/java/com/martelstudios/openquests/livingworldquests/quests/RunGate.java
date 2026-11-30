package com.martelstudios.openquests.livingworldquests.quests;

import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.livingworldquests.run.RunIdentity;
import com.martelstudios.openquests.livingworldquests.run.RunOutcome;

import javax.annotation.Nullable;

/** Lets a run constraint veto a matching moment before it increments a quest. */
@FunctionalInterface
public interface RunGate {

    /** Lets delayed payouts express the absence of a run identity. */
    boolean admits(AbstractQuestProgression<?> quest, @Nullable RunIdentity run);

    /** Allows a constraint to account for the cause of the run's end. */
    default boolean admitsOutcome(AbstractQuestProgression<?> quest, RunOutcome outcome) {
        return admits(quest, outcome.run().identity());
    }
}
