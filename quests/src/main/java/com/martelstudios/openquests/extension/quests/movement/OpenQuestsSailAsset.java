package com.martelstudios.openquests.extension.quests.movement;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;

/**
 * Travel by boat over a number of metres, or for a number of seconds. {@code TargetQuantity} is the
 * distance or the duration, as {@code Measure} says.
 */
public class OpenQuestsSailAsset extends TravelQuestAsset {

    public static final BuilderCodec<OpenQuestsSailAsset> CODEC =
        BuilderCodec.builder(OpenQuestsSailAsset.class, OpenQuestsSailAsset::new, TravelQuestAsset.BASE_CODEC)
                    .documentation("Counts movement aboard a boat, as its driver or its passenger.")
                    .build();

    private OpenQuestsSailAsset() {}

    @Override
    public QuantityQuestProgression.Builder<SailQuestProgression, ?> builder() {
        return QuantityQuestProgression.Builder.of(new SailQuestProgression(), getId());
    }
}
