package com.martelstudios.openquests.livingworldquests.quests.runended;

import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.livingworldquests.quests.LwePlayerMoments;
import com.martelstudios.openquests.livingworldquests.run.RunEndCreditListener;
import com.martelstudios.openquests.livingworldquests.run.RunEndSettlement;
import com.martelstudios.openquests.livingworldquests.run.RunOutcome;

import java.util.concurrent.CompletionStage;
import java.util.function.Predicate;

/** Wires the objective through the core's progression registration. */
public final class RunEndedFeature implements RunEndCreditListener {

    private final LwePlayerMoments moments;

    /** Gives this feature access to the shared player credit path. */
    public RunEndedFeature(LwePlayerMoments moments) {
        this.moments = moments;
    }

    /** Keeps asset decoding available independently of LWE readiness. */
    public void register(QuestProgressionService progression, RunEndSettlement settlement) {
        progression.registerQuestType("LivingWorldQuestsRunEnded", LivingWorldQuestsRunEndedQuestAsset.class,
            LivingWorldQuestsRunEndedQuestAsset.CODEC, RunEndedQuestProgression.class, RunEndedQuestProgression.CODEC);
        settlement.subscribe(this);
    }

    /** Gives each participant credit for the shared run. */
    @Override
    public CompletionStage<Void> creditEnd(RunOutcome moment, Predicate<AbstractQuestProgression<?>> within) {
        return moments.countBeforeEnd(moment.run().participants(), RunEndedQuestProgression.class,
            moment, quest -> within.test(quest) && quest.accepts(moment));
    }
}
