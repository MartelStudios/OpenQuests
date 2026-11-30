package com.martelstudios.openquests.livingworldquests.quests.playeraction;

import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.livingworldquests.quests.LwePlayerMoments;
import com.martelstudios.openquests.livingworldquests.run.PlayerAction;
import com.martelstudios.openquests.livingworldquests.run.PlayerActionListener;
import com.martelstudios.openquests.livingworldquests.run.RunEvents;

import java.util.List;

/** Wires the objective through the core's progression registration. */
public final class PlayerActionFeature implements PlayerActionListener {

    private final LwePlayerMoments moments;

    /** Gives this feature access to the shared player credit path. */
    public PlayerActionFeature(LwePlayerMoments moments) {
        this.moments = moments;
    }

    /** Keeps asset decoding available independently of LWE readiness. */
    public void register(QuestProgressionService progression, RunEvents events) {
        progression.registerQuestType("LivingWorldQuestsPlayerAction", LivingWorldQuestsPlayerActionQuestAsset.class,
            LivingWorldQuestsPlayerActionQuestAsset.CODEC, PlayerActionQuestProgression.class, PlayerActionQuestProgression.CODEC);
        events.subscribe(this);
    }

    /** Credits the reported player for this personal objective. */
    @Override
    public void onAction(PlayerAction moment) {
        if (moment.player() == null) return;

        moments.count(List.of(moment.player()), PlayerActionQuestProgression.class,
            moment.run().identity(), quest -> quest.accepts(moment));
    }
}
