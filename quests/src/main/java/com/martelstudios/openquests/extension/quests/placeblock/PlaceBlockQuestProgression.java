package com.martelstudios.openquests.extension.quests.placeblock;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.extension.quests.block.BlockAction;
import com.martelstudios.openquests.extension.quests.block.BlockActionQuestProgression;
import com.martelstudios.openquests.extension.quests.item.OpenQuestsItemFilter;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class PlaceBlockQuestProgression extends BlockActionQuestProgression<PlaceBlockQuestProgression> {

    public static final BuilderCodec<PlaceBlockQuestProgression> CODEC = BuilderCodec.builder(PlaceBlockQuestProgression.class, PlaceBlockQuestProgression::new, BlockActionQuestProgression.BASE_CODEC)
                                                                              .append(new KeyedCodec<>("BlockToPlace", OpenQuestsItemFilter.CODEC), (quest, block) -> quest.blockToPlace = block, quest -> quest.blockToPlace)
                                                                              .documentation("Overrides the block filter for this instance, falling back to the asset when omitted.")
                                                                              .add()
                                                                              .documentation("Stores progress for a quest about placing blocks.")
                                                                              .build();

    /**
     * Overrides the asset's block for this instance alone.
     */
    @Nullable
    private OpenQuestsItemFilter blockToPlace;

    @Override
    public OpenQuestsPlaceBlockAsset getAsset() {
        return (OpenQuestsPlaceBlockAsset) super.getAsset();
    }

    /**
     * @return this instance's block if one was set on it, the asset's otherwise.
     */
    @Nonnull
    public OpenQuestsItemFilter getBlockToPlace() {
        return blockToPlace != null ? blockToPlace : getAsset().getBlockToPlace();
    }

    protected PlaceBlockQuestProgression() {}

    /**
     * Sets up a place quest, whose block can be overridden for that quest alone.
     */
    public static final class Builder extends QuantityQuestProgression.Builder<PlaceBlockQuestProgression, Builder> {
        Builder(@Nonnull OpenQuestsPlaceBlockAsset asset) {
            super(new PlaceBlockQuestProgression(), asset.getId());
        }

        /**
         * Overrides the asset's block for this quest alone.
         */
        public Builder blockToPlace(@Nullable OpenQuestsItemFilter blockToPlace) {
            quest().blockToPlace = blockToPlace;
            return this;
        }
    }

    @Nonnull
    @Override
    public OpenQuestsItemFilter getBlockFilter() {
        return getBlockToPlace();
    }

    @Override
    protected boolean counts(@Nonnull BlockAction action) {
        return action == BlockAction.PLACE;
    }
}
