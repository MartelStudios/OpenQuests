package com.martelstudios.openquests.extension.quests.movement;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestAsset;

/**
 * Jump a number of times. {@code TargetQuantity} is the count.
 */
public class OpenQuestsJumpAsset extends QuantityQuestAsset {

    public static final BuilderCodec<OpenQuestsJumpAsset> CODEC =
        BuilderCodec.builder(OpenQuestsJumpAsset.class, OpenQuestsJumpAsset::new, QuantityQuestAsset.BASE_CODEC)
                    .documentation("Counts jumps toward a target.")
                    .build();

    private OpenQuestsJumpAsset() {}

    @Override
    public QuantityQuestProgression.Builder<JumpQuestProgression, ?> builder() {
        return QuantityQuestProgression.Builder.of(new JumpQuestProgression(), getId());
    }
}
