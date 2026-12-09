package com.martelstudios.openquests.extension.quests.useblock;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.extension.quests.item.OpenQuestsItemFilter;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class UseBlockQuestProgression extends QuantityQuestProgression<UseBlockQuestProgression> {

    public static final BuilderCodec<UseBlockQuestProgression> CODEC = BuilderCodec.builder(UseBlockQuestProgression.class, UseBlockQuestProgression::new, QuantityQuestProgression.BASE_CODEC)
                                                                                   .append(new KeyedCodec<>("BlockToUse", OpenQuestsItemFilter.CODEC), (quest, block) -> quest.blockToUse = block, quest -> quest.blockToUse)
                                                                                   .documentation("Overrides the block filter for this instance, falling back to the asset when omitted.")
                                                                                   .add()
                                                                                   .documentation("Stores progress for a quest about interacting with blocks.")
                                                                                   .build();

    /**
     * Overrides the asset's block for this instance alone.
     */
    @Nullable
    private OpenQuestsItemFilter blockToUse;

    @Override
    public OpenQuestsUseBlockAsset getAsset() {
        return (OpenQuestsUseBlockAsset) super.getAsset();
    }

    /**
     * @return this instance's block if one was set on it, the asset's otherwise.
     */
    @Nonnull
    public OpenQuestsItemFilter getBlockToUse() {
        return blockToUse != null ? blockToUse : getAsset().getBlockToUse();
    }

    protected UseBlockQuestProgression() {}

    /**
     * Sets up a use block quest, whose block can be overridden for that quest alone.
     */
    public static final class Builder extends QuantityQuestProgression.Builder<UseBlockQuestProgression, Builder> {
        Builder(@Nonnull OpenQuestsUseBlockAsset asset) {
            super(new UseBlockQuestProgression(), asset.getId());
        }

        /**
         * Overrides the asset's block for this quest alone.
         */
        public Builder blockToUse(@Nullable OpenQuestsItemFilter blockToUse) {
            quest().blockToUse = blockToUse;
            return this;
        }
    }
}
