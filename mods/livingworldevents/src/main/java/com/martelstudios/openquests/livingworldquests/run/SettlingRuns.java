package com.martelstudios.openquests.livingworldquests.run;

import com.martelstudios.openquests.core.models.AbstractQuestProgression;

import java.util.concurrent.CompletionStage;
import java.util.function.Predicate;

/** Tells which ended runs are still settling their final credit, and replays it for a late participant. */
public interface SettlingRuns {

    /** A run settling has left LWE's live list but must not count as vanished yet. */
    boolean isSettling(RunIdentity run);

    /** Gives a recorded ending's final credit to the selected quests of its participants now online. */
    CompletionStage<Void> creditLate(RunOutcome outcome, Predicate<AbstractQuestProgression<?>> within);
}
