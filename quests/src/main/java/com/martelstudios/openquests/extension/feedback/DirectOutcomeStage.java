package com.martelstudios.openquests.extension.feedback;

import javax.annotation.Nonnull;

/**
 * Plays every outcome at once, over the one before if it is still there.
 */
public final class DirectOutcomeStage implements OutcomeStage {

    @Nonnull
    @Override
    public Submission submit(@Nonnull QuestOutcome outcome) {
        outcome.play();
        return Submission.OVER;
    }
}
