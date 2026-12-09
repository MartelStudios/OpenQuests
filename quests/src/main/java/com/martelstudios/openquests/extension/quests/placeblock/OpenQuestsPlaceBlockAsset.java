package com.martelstudios.openquests.extension.quests.placeblock;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.extension.quests.block.BlockActionQuestAsset;
import com.martelstudios.openquests.extension.quests.item.OpenQuestsItemFilter;

/**
 * Place a number of blocks.
 */
public class OpenQuestsPlaceBlockAsset extends BlockActionQuestAsset {

    public static final BuilderCodec<OpenQuestsPlaceBlockAsset> CODEC =
        BuilderCodec.builder(OpenQuestsPlaceBlockAsset.class, OpenQuestsPlaceBlockAsset::new, BlockActionQuestAsset.BASE_CODEC)
            .append(new KeyedCodec<>("BlockToPlace", OpenQuestsItemFilter.CODEC), (asset, block) -> asset.blockToPlace = block, asset -> asset.blockToPlace)
            .documentation("Filter for blocks that count when placed.")
            .add()
            .documentation("Defines a quest for placing blocks.")
            .build();

    protected OpenQuestsItemFilter blockToPlace;

    private OpenQuestsPlaceBlockAsset() {}

    @Override
    public PlaceBlockQuestProgression.Builder builder() {
        return new PlaceBlockQuestProgression.Builder(this);
    }

    /**
     * @return the blocks counted, unless a running quest names its own.
     */
    public OpenQuestsItemFilter getBlockToPlace() {
        return blockToPlace;
    }
}
