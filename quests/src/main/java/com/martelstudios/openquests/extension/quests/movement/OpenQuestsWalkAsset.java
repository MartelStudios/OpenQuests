package com.martelstudios.openquests.extension.quests.movement;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;

/**
 * Walk a number of metres, or for a number of seconds. {@code TargetQuantity} is the distance or the
 * duration, as {@code Measure} says.
 */
public class OpenQuestsWalkAsset extends TravelQuestAsset {

    public static final BuilderCodec<OpenQuestsWalkAsset> CODEC =
        BuilderCodec.builder(OpenQuestsWalkAsset.class, OpenQuestsWalkAsset::new, TravelQuestAsset.BASE_CODEC)
                    .documentation("Counts movement at the walking pace.")
                    .build();

    private OpenQuestsWalkAsset() {}

    @Override
    public QuantityQuestProgression.Builder<WalkQuestProgression, ?> builder() {
        return QuantityQuestProgression.Builder.of(new WalkQuestProgression(), getId());
    }
}
