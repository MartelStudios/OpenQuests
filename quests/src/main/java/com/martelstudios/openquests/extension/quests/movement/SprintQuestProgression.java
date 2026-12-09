package com.martelstudios.openquests.extension.quests.movement;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.protocol.MovementStates;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;

import javax.annotation.Nonnull;

public class SprintQuestProgression extends TravelQuestProgression<SprintQuestProgression> {

    public static final BuilderCodec<SprintQuestProgression> CODEC =
        BuilderCodec.builder(SprintQuestProgression.class, SprintQuestProgression::new, QuantityQuestProgression.BASE_CODEC)
                    .documentation("Stores progress toward a sprinting target.")
                    .build();

    protected SprintQuestProgression() {}

    @Override
    public OpenQuestsSprintAsset getAsset() {
        return (OpenQuestsSprintAsset) super.getAsset();
    }

    /**
     * The fastest pace, held down for as long as it lasts, so a quest counting it is a quest about
     * keeping it up rather than about the ground covered.
     */
    @Override
    protected boolean isAtPace(@Nonnull MovementStates states) {
        return states.sprinting && states.onGround;
    }

    @Nonnull
    @Override
    protected String getPaceKey() {
        return "sprint";
    }
}
