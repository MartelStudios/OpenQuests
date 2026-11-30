package com.martelstudios.openquests.livingworldquests.quests.runstep;

import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.livingworldquests.quests.LwePlayerMoments;
import com.martelstudios.openquests.livingworldquests.run.RunEvents;
import com.martelstudios.openquests.livingworldquests.run.RunLifecycleListener;
import com.martelstudios.openquests.livingworldquests.run.RunStepReached;

/** Wires the objective through the core's progression registration. */
public final class RunStepFeature implements RunLifecycleListener {

    private final LwePlayerMoments moments;

    /** Gives this feature access to the shared player credit path. */
    public RunStepFeature(LwePlayerMoments moments) {
        this.moments = moments;
    }

    /** Keeps asset decoding available independently of LWE readiness. */
    public void register(QuestProgressionService progression, RunEvents events) {
        progression.registerQuestType("LivingWorldQuestsRunStep", LivingWorldQuestsRunStepQuestAsset.class,
            LivingWorldQuestsRunStepQuestAsset.CODEC, RunStepQuestProgression.class, RunStepQuestProgression.CODEC);
        events.subscribe(this);
    }

    /** Gives each participant credit for the shared run. */
    @Override
    public void onStep(RunStepReached moment) {
        moments.count(moment.run().participants(), RunStepQuestProgression.class,
            moment.run().identity(), quest -> quest.accepts(moment));
    }
}
