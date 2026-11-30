package com.martelstudios.openquests.livingworldquests.quests.runjoined;

import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.livingworldquests.quests.LwePlayerMoments;
import com.martelstudios.openquests.livingworldquests.run.RunEvents;
import com.martelstudios.openquests.livingworldquests.run.RunJoin;
import com.martelstudios.openquests.livingworldquests.run.RunLifecycleListener;

import java.util.List;

/** Wires the objective through the core's progression registration. */
public final class RunJoinedFeature implements RunLifecycleListener {

    private final LwePlayerMoments moments;

    /** Gives this feature access to the shared player credit path. */
    public RunJoinedFeature(LwePlayerMoments moments) {
        this.moments = moments;
    }

    /** Keeps asset decoding available independently of LWE readiness. */
    public void register(QuestProgressionService progression, RunEvents events) {
        progression.registerQuestType("LivingWorldQuestsRunJoined", LivingWorldQuestsRunJoinedQuestAsset.class,
            LivingWorldQuestsRunJoinedQuestAsset.CODEC, RunJoinedQuestProgression.class, RunJoinedQuestProgression.CODEC);
        events.subscribe(this);
    }

    /** Credits the reported player for this personal objective. */
    @Override
    public void onJoined(RunJoin moment) {
        if (moment.player() == null) return;

        moments.count(List.of(moment.player()), RunJoinedQuestProgression.class,
            moment.run().identity(), quest -> quest.accepts(moment));
    }
}
