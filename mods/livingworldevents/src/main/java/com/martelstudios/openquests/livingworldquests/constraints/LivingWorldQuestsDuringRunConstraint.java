package com.martelstudios.openquests.livingworldquests.constraints;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.core.constraints.QuestConstraint;

/** Binds a quest and its objectives to the run that offered it. */
public final class LivingWorldQuestsDuringRunConstraint extends QuestConstraint {

    public static final BuilderCodec<LivingWorldQuestsDuringRunConstraint> CODEC =
        BuilderCodec.builder(LivingWorldQuestsDuringRunConstraint.class, LivingWorldQuestsDuringRunConstraint::new,
                QuestConstraint.BASE_CODEC)
            .documentation("Requires the quest to finish during the Living World Events run that offered it.")
            .build();

    private LivingWorldQuestsDuringRunConstraint() {}
}
