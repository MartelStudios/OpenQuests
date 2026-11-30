package com.martelstudios.openquests.livingworldquests.run;

import com.martelstudios.openquests.core.models.AbstractQuestProgression;

import java.util.concurrent.CompletionStage;
import java.util.function.Predicate;

/** Separates final objective credit from listeners that settle the run afterward. */
@FunctionalInterface
public interface RunEndCreditListener {

    /** Lets final credit finish on player threads before an incomplete quest can fail, within the quests selected. */
    CompletionStage<Void> creditEnd(RunOutcome outcome, Predicate<AbstractQuestProgression<?>> within);
}
