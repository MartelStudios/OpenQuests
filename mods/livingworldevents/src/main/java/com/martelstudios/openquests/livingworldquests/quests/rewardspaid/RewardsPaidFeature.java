package com.martelstudios.openquests.livingworldquests.quests.rewardspaid;

import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.livingworldquests.quests.LwePlayerMoments;
import com.martelstudios.openquests.livingworldquests.run.RewardListener;
import com.martelstudios.openquests.livingworldquests.run.RewardShare;
import com.martelstudios.openquests.livingworldquests.run.RunEvents;

import java.util.List;

/** Wires the objective through the core's progression registration. */
public final class RewardsPaidFeature implements RewardListener {

    private final LwePlayerMoments moments;

    /** Gives this feature access to the shared player credit path. */
    public RewardsPaidFeature(LwePlayerMoments moments) {
        this.moments = moments;
    }

    /** Keeps asset decoding available independently of LWE readiness. */
    public void register(QuestProgressionService progression, RunEvents events) {
        progression.registerQuestType("LivingWorldQuestsRewardsPaid", LivingWorldQuestsRewardsPaidQuestAsset.class,
            LivingWorldQuestsRewardsPaidQuestAsset.CODEC, RewardsPaidQuestProgression.class, RewardsPaidQuestProgression.CODEC);
        events.subscribe(this);
    }

    /** Credits the reported player for this personal objective. */
    @Override
    public void onReward(RewardShare moment) {
        if (moment.player() == null) return;

        moments.count(List.of(moment.player()), RewardsPaidQuestProgression.class,
            null, quest -> quest.accepts(moment));
    }
}
