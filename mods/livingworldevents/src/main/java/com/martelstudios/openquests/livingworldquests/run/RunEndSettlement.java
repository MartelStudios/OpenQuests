package com.martelstudios.openquests.livingworldquests.run;

import com.hypixel.hytale.logger.HytaleLogger;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;

import java.util.ArrayList;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

/** Lets final objective credit finish before run closure can fail an unfinished quest. */
public final class RunEndSettlement implements RunLifecycleListener, SettlingRuns {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();
    // Let the run close even when a player thread never finishes its final credit.
    private static final long FINAL_CREDIT_TIMEOUT_SECONDS = 10;

    private final Subscribers<RunEndCreditListener> credits = new Subscribers<>();
    private final Subscribers<RunCloseListener> closers = new Subscribers<>();
    private final Set<RunIdentity> settling = ConcurrentHashMap.newKeySet();

    /** Adds work that must finish before the run is closed. */
    public void subscribe(RunEndCreditListener listener) {
        credits.add(listener);
    }

    /** Adds a listener told once final credit has settled. */
    public void subscribe(RunCloseListener listener) {
        closers.add(listener);
    }

    /** Keeps duplicate end events from settling the same run concurrently. */
    @Override
    public void onEnded(RunOutcome outcome) {
        RunIdentity run = outcome.run().identity();
        if (!settling.add(run)) return;

        credit(outcome, quest -> true).whenComplete((ignored, failure) -> {
            try {
                if (failure != null) LOGGER.atWarning().withCause(failure).log("Final quest credit failed for run %s", run);
                closers.each(listener -> listener.onClosed(outcome));
            } finally {
                settling.remove(run);
            }
        });
    }

    /** Runs the same final credit as the ending, limited to the quests selected. */
    @Override
    public CompletionStage<Void> creditLate(RunOutcome outcome, Predicate<AbstractQuestProgression<?>> within) {
        return credit(outcome, within);
    }

    private CompletableFuture<Void> credit(RunOutcome outcome, Predicate<AbstractQuestProgression<?>> within) {
        var completions = new ArrayList<CompletableFuture<Void>>();
        credits.each(listener -> completions.add(listener.creditEnd(outcome, within).toCompletableFuture()));
        return CompletableFuture.allOf(completions.toArray(CompletableFuture<?>[]::new))
            .orTimeout(FINAL_CREDIT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }

    /** Lets absence checks treat a run still settling as alive. */
    @Override
    public boolean isSettling(RunIdentity run) {
        return settling.contains(run);
    }
}
