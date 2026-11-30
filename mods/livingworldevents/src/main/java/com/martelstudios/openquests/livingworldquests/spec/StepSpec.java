package com.martelstudios.openquests.livingworldquests.spec;

import com.martelstudios.openquests.livingworldquests.run.RunSnapshot;
import com.martelstudios.openquests.livingworldquests.run.RunStep;
import com.martelstudios.openquests.livingworldquests.run.RunStepReached;

import javax.annotation.Nullable;
import java.math.BigDecimal;
import java.util.function.Predicate;

/** Recognizes a milestone and optionally narrows its boss or value. */
public record StepSpec(RunStep step, @Nullable String bossId, @Nullable Integer minValue,
                       @Nullable String value) implements Predicate<RunStepReached> {

    /** Credits steps only while their reported value holds. */
    @Override
    public boolean test(RunStepReached reached) {
        String actual = reached.value();
        if (reached.step() != step || actual == null || !matchesBoss(reached.bossId())) return false;
        return AnyValue.matches(value, actual) && (minValue == null || meetsMinimum(actual, minValue));
    }

    /** Judges a live run by the steps it reports, as a late joiner or a dialogue sees it. */
    public boolean heldBy(RunSnapshot run) {
        return run.steps().entrySet().stream().anyMatch(entry -> {
            var key = entry.getKey();
            return test(new RunStepReached(run, key.step(), key.bossId(), entry.getValue(), null)) && !diedSince(run, key);
        });
    }

    // LWE keeps a boss's made fact after its death, so only a living boss still holds BossMade.
    private static boolean diedSince(RunSnapshot run, RunSnapshot.StepKey key) {
        return key.step() == RunStep.BOSS_MADE
            && run.steps().get(new RunSnapshot.StepKey(RunStep.BOSS_DEAD, key.bossId())) != null;
    }

    /** The first boss can emit both forms, so a filter selects one form only. */
    private boolean matchesBoss(@Nullable String actual) {
        return bossId == null ? actual == null : actual != null && AnyValue.matches(bossId, actual);
    }

    private static boolean meetsMinimum(String actual, int minimum) {
        try {
            return new BigDecimal(actual).compareTo(BigDecimal.valueOf(minimum)) >= 0;
        } catch (NumberFormatException nonNumeric) {
            return false;
        }
    }
}
