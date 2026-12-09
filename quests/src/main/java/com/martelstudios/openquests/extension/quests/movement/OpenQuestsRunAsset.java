package com.martelstudios.openquests.extension.quests.movement;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;

/**
 * Run a number of metres, or for a number of seconds. {@code TargetQuantity} is the distance or the
 * duration, as {@code Measure} says.
 */
public class OpenQuestsRunAsset extends TravelQuestAsset {

    public static final BuilderCodec<OpenQuestsRunAsset> CODEC =
        BuilderCodec.builder(OpenQuestsRunAsset.class, OpenQuestsRunAsset::new, TravelQuestAsset.BASE_CODEC)
                    .documentation("Counts movement at the normal running pace.")
                    .build();

    private OpenQuestsRunAsset() {}

    @Override
    public QuantityQuestProgression.Builder<RunQuestProgression, ?> builder() {
        return QuantityQuestProgression.Builder.of(new RunQuestProgression(), getId());
    }
}
