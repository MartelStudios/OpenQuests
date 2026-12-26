package com.martelstudios.openquests.extension.feedback;

import javax.annotation.Nonnull;
import java.util.function.BooleanSupplier;

/**
 * Plays outcomes on a stage that may go away while the server runs, and on another without it.
 */
public final class OptionalOutcomeStage implements OutcomeStage {

    private final BooleanSupplier available;
    private final OutcomeStage preferred;
    private final OutcomeStage fallback;

    /**
     * @param available whether {@code preferred} can be used, asked for every outcome
     */
    public OptionalOutcomeStage(@Nonnull BooleanSupplier available, @Nonnull OutcomeStage preferred, @Nonnull OutcomeStage fallback) {
        this.available = available;
        this.preferred = preferred;
        this.fallback = fallback;
    }

    @Nonnull
    @Override
    public Submission submit(@Nonnull QuestOutcome outcome) {
        return (available.getAsBoolean() ? preferred : fallback).submit(outcome);
    }
}
