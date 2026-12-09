package com.martelstudios.openquests.extension.quests.consumeitem;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.core.Message;
import com.martelstudios.openquests.extension.quests.item.OpenQuestsItemFilter;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class ConsumeItemQuestProgression extends QuantityQuestProgression<ConsumeItemQuestProgression> {

    public static final BuilderCodec<ConsumeItemQuestProgression> CODEC = BuilderCodec.builder(ConsumeItemQuestProgression.class, ConsumeItemQuestProgression::new, QuantityQuestProgression.BASE_CODEC)
                                                                                      .append(new KeyedCodec<>("ItemToConsume", OpenQuestsItemFilter.CODEC), (quest, item) -> quest.itemToConsume = item, quest -> quest.itemToConsume)
                                                                                      .documentation("Overrides the item filter for this instance, falling back to the asset when omitted.")
                                                                                      .add()
                                                                                      .documentation("Stores progress for a quest about consuming items.")
                                                                                      .build();

    /**
     * Overrides the asset's item for this instance alone.
     */
    @Nullable
    private OpenQuestsItemFilter itemToConsume;

    @Override
    public OpenQuestsConsumeItemAsset getAsset() {
        return (OpenQuestsConsumeItemAsset) super.getAsset();
    }

    /**
     * @return this instance's item if one was set on it, the asset's otherwise.
     */
    @Nonnull
    public OpenQuestsItemFilter getItemToConsume() {
        return itemToConsume != null ? itemToConsume : getAsset().getItemToConsume();
    }

    protected ConsumeItemQuestProgression() {}

    /**
     * Sets up a consume quest, whose item can be overridden for that quest alone.
     */
    public static final class Builder extends QuantityQuestProgression.Builder<ConsumeItemQuestProgression, Builder> {
        Builder(@Nonnull OpenQuestsConsumeItemAsset asset) {
            super(new ConsumeItemQuestProgression(), asset.getId());
        }

        /**
         * Overrides the asset's item for this quest alone.
         */
        public Builder itemToConsume(@Nullable OpenQuestsItemFilter itemToConsume) {
            quest().itemToConsume = itemToConsume;
            return this;
        }
    }

    @Nonnull
    @Override
    public Message getDefaultTitle() {
        var asset = getAsset();
        if (asset == null || getItemToConsume() == null) return super.getDefaultTitle();

        return countedTitle("openquests.quest.default.consume", getItemToConsume());
    }
}
