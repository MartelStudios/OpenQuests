package com.martelstudios.openquests.extension.quests.movement;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;

/**
 * Sprint a number of metres, or for a number of seconds. {@code TargetQuantity} is the distance or the
 * duration, as {@code Measure} says.
 */
public class OpenQuestsSprintAsset extends TravelQuestAsset {

    public static final BuilderCodec<OpenQuestsSprintAsset> CODEC =
        BuilderCodec.builder(OpenQuestsSprintAsset.class, OpenQuestsSprintAsset::new, TravelQuestAsset.BASE_CODEC)
                    .documentation("Counts movement at the sprinting pace.")
                    .build();

    private OpenQuestsSprintAsset() {}

    @Override
    public QuantityQuestProgression.Builder<SprintQuestProgression, ?> builder() {
        return QuantityQuestProgression.Builder.of(new SprintQuestProgression(), getId());
    }
}
