package com.martelstudios.openquests.extension.quests.movement;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;

/**
 * Drive a boat over a number of metres, or for a number of seconds. {@code TargetQuantity} is the
 * distance or the duration, as {@code Measure} says.
 */
public class OpenQuestsRowAsset extends TravelQuestAsset {

    public static final BuilderCodec<OpenQuestsRowAsset> CODEC =
        BuilderCodec.builder(OpenQuestsRowAsset.class, OpenQuestsRowAsset::new, TravelQuestAsset.BASE_CODEC)
                    .documentation("Counts movement while driving a boat, the passenger not included.")
                    .build();

    private OpenQuestsRowAsset() {}

    @Override
    public QuantityQuestProgression.Builder<RowQuestProgression, ?> builder() {
        return QuantityQuestProgression.Builder.of(new RowQuestProgression(), getId());
    }
}
