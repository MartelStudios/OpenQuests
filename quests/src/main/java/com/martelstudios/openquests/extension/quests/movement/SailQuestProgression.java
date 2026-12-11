package com.martelstudios.openquests.extension.quests.movement;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.extension.quests.playertick.BoatSeat;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;

import javax.annotation.Nonnull;

public class SailQuestProgression extends BoatQuestProgression<SailQuestProgression> {

    public static final BuilderCodec<SailQuestProgression> CODEC =
        BuilderCodec.builder(SailQuestProgression.class, SailQuestProgression::new, QuantityQuestProgression.BASE_CODEC)
                    .documentation("Stores progress toward a boat travel target.")
                    .build();

    protected SailQuestProgression() {}

    @Override
    public OpenQuestsSailAsset getAsset() {
        return (OpenQuestsSailAsset) super.getAsset();
    }

    /**
     * Driver and passenger make the same journey.
     */
    @Override
    protected boolean countsFrom(@Nonnull BoatSeat seat) {
        return seat != BoatSeat.NONE;
    }

    @Nonnull
    @Override
    protected String getPaceKey() {
        return "sail";
    }
}
