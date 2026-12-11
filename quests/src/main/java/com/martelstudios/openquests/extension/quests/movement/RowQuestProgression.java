package com.martelstudios.openquests.extension.quests.movement;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.extension.quests.playertick.BoatSeat;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;

import javax.annotation.Nonnull;

public class RowQuestProgression extends BoatQuestProgression<RowQuestProgression> {

    public static final BuilderCodec<RowQuestProgression> CODEC =
        BuilderCodec.builder(RowQuestProgression.class, RowQuestProgression::new, QuantityQuestProgression.BASE_CODEC)
                    .documentation("Stores progress toward a rowing target.")
                    .build();

    protected RowQuestProgression() {}

    @Override
    public OpenQuestsRowAsset getAsset() {
        return (OpenQuestsRowAsset) super.getAsset();
    }

    /**
     * Only the driver holds the oars.
     */
    @Override
    protected boolean countsFrom(@Nonnull BoatSeat seat) {
        return seat == BoatSeat.DRIVER;
    }

    @Nonnull
    @Override
    protected String getPaceKey() {
        return "row";
    }
}
