package com.martelstudios.openquests.livingworldquests.run;

import java.util.concurrent.CompletionStage;

/** Separates final objective credit from listeners that settle the run afterward. */
@FunctionalInterface
public interface RunEndCreditListener {

    /** Lets final credit finish on player threads before an incomplete quest can fail. */
    CompletionStage<Void> creditEnd(RunOutcome outcome);
}
