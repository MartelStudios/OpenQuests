package com.martelstudios.openquests.extension.feedback;

import javax.annotation.Nonnull;

/**
 * Decides when a player sees how a quest ended.
 */
@FunctionalInterface
public interface OutcomeStage {

    /**
     * Has the outcome played, now or when its turn comes.
     */
    @Nonnull
    Submission submit(@Nonnull QuestOutcome outcome);
}
