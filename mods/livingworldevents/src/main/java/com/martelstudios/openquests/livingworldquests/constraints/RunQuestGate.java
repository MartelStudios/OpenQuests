package com.martelstudios.openquests.livingworldquests.constraints;

import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.livingworldquests.assignments.RunOccasion;
import com.martelstudios.openquests.livingworldquests.quests.RunGate;
import com.martelstudios.openquests.livingworldquests.run.RunEnding;
import com.martelstudios.openquests.livingworldquests.run.RunIdentity;
import com.martelstudios.openquests.livingworldquests.run.RunOutcome;

import javax.annotation.Nullable;
import java.util.Optional;

/** Protects every Living World Events objective under a run-bound quest. */
public final class RunQuestGate implements RunGate {

    /** Reads the origin rather than inferring a run from current player or world state. */
    @Override
    public boolean admits(AbstractQuestProgression<?> quest, @Nullable RunIdentity run) {
        return !requiresRun(quest) || (run != null && assignedRun(quest).filter(run::equals).isPresent());
    }

    /** A broken run cannot finish an objective that must succeed within that run. */
    @Override
    public boolean admitsOutcome(AbstractQuestProgression<?> quest, RunOutcome outcome) {
        if (!requiresRun(quest)) return true;

        var run = outcome.run().identity();
        return outcome.ending().orElse(null) != RunEnding.BROKEN
            && assignedRun(quest).filter(run::equals).isPresent();
    }

    private static boolean requiresRun(AbstractQuestProgression<?> quest) {
        for (var ancestor = quest; ancestor != null; ancestor = ancestor.getParent()) {
            if (constrained(ancestor.getAsset())) return true;
        }
        return false;
    }

    static Optional<RunIdentity> assignedRun(AbstractQuestProgression<?> quest) {
        return RunOccasion.runOf(quest.getHead().getOrigin());
    }

    /** Gives validation and credit the same definition of a run-bound asset. */
    public static boolean constrained(@Nullable OpenQuestAsset asset) {
        if (asset == null) return false;

        for (var constraint : asset.getConstraints()) {
            if (constraint instanceof LivingWorldQuestsDuringRunConstraint) return true;
        }
        return false;
    }
}
