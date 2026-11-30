package com.martelstudios.openquests.livingworldquests.quests.runjoined;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.livingworldquests.quests.LivingWorldQuestsQuestAsset;
import com.martelstudios.openquests.livingworldquests.quests.LweQuestProgression;

/** Lets authors ask players to join event runs as a participant. */
public final class LivingWorldQuestsRunJoinedQuestAsset extends LivingWorldQuestsQuestAsset {

    public static final BuilderCodec<LivingWorldQuestsRunJoinedQuestAsset> CODEC =
        BuilderCodec.builder(LivingWorldQuestsRunJoinedQuestAsset.class, LivingWorldQuestsRunJoinedQuestAsset::new, LivingWorldQuestsQuestAsset.BASE_CODEC)
            .documentation("Defines an objective to join event runs as a participant.")
            .build();

    private LivingWorldQuestsRunJoinedQuestAsset() {}

    /** Creates an instance that shares the asset's filters by default. */
    @Override
    public LweQuestProgression.Builder<RunJoinedQuestProgression, ?> builder() {
        return LweQuestProgression.Builder.of(new RunJoinedQuestProgression(), getId());
    }
}
