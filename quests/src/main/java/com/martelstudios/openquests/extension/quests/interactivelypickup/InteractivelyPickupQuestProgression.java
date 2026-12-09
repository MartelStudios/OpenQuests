package com.martelstudios.openquests.extension.quests.interactivelypickup;

import com.hypixel.hytale.server.core.Message;

import javax.annotation.Nonnull;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.extension.quests.item.OpenQuestsItemFilter;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class InteractivelyPickupQuestProgression extends QuantityQuestProgression<InteractivelyPickupQuestProgression> {

    public static final BuilderCodec<InteractivelyPickupQuestProgression> CODEC = BuilderCodec.builder(InteractivelyPickupQuestProgression.class, InteractivelyPickupQuestProgression::new, QuantityQuestProgression.BASE_CODEC)
                                                                                              .append(new KeyedCodec<>("ItemToPickup", OpenQuestsItemFilter.CODEC), (quest, item) -> quest.itemToPickup = item, quest -> quest.itemToPickup)
                                                                                              .documentation("Overrides the item filter for this instance, falling back to the asset when omitted.")
                                                                                              .add()
                                                                                              .documentation("Stores progress for a quest about harvesting items through an interaction.")
                                                                                              .build();

    @Nullable
    private OpenQuestsItemFilter itemToPickup;

    @Override
    public OpenQuestsInteractivelyPickupAsset getAsset() {
        return (OpenQuestsInteractivelyPickupAsset) super.getAsset();
    }

    /**
     * @return this instance's item if one was set on it, the asset's otherwise.
     */
    @Nonnull
    public OpenQuestsItemFilter getItemToPickup() {
        return itemToPickup != null ? itemToPickup : getAsset().getItemToPickup();
    }

    protected InteractivelyPickupQuestProgression() {}

    /**
     * Sets up an interactive pickup quest, whose item can be overridden for that quest alone.
     */
    public static final class Builder extends QuantityQuestProgression.Builder<InteractivelyPickupQuestProgression, Builder> {
        Builder(@Nonnull OpenQuestsInteractivelyPickupAsset asset) {
            super(new InteractivelyPickupQuestProgression(), asset.getId());
        }

        /**
         * Overrides the asset's item for this quest alone.
         */
        public Builder itemToPickup(@Nullable OpenQuestsItemFilter itemToPickup) {
            quest().itemToPickup = itemToPickup;
            return this;
        }
    }

    @Nonnull
    @Override
    public Message getDefaultTitle() {
        var asset = getAsset();
        if (asset == null || getItemToPickup() == null) return super.getDefaultTitle();

        return countedTitle("openquests.quest.default.pickup", getItemToPickup());
    }
}
