package com.martelstudios.openquests.extension.quests.useblock;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.extension.quests.item.OpenQuestsItemFilter;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestAsset;

/**
 * Interact with a block a number of times.
 */
public class OpenQuestsUseBlockAsset extends QuantityQuestAsset {

    public static final BuilderCodec<OpenQuestsUseBlockAsset> CODEC =
        BuilderCodec.builder(OpenQuestsUseBlockAsset.class, OpenQuestsUseBlockAsset::new, QuantityQuestAsset.BASE_CODEC)
                    .append(new KeyedCodec<>("BlockToUse", OpenQuestsItemFilter.CODEC), (asset, block) -> asset.blockToUse = block, asset -> asset.blockToUse)
                    .documentation("Filter for blocks whose interactions count.")
                    .add()
                    .documentation("Defines a quest for interacting with blocks.")
                    .build();

    protected OpenQuestsItemFilter blockToUse;

    private OpenQuestsUseBlockAsset() {}

    @Override
    public UseBlockQuestProgression.Builder builder() {
        return new UseBlockQuestProgression.Builder(this);
    }

    public OpenQuestsItemFilter getBlockToUse() {
        return blockToUse;
    }
}
