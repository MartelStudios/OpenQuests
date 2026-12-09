package com.martelstudios.openquests.extension.quests.breakblock;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.extension.quests.block.BlockActionQuestAsset;
import com.martelstudios.openquests.extension.quests.item.OpenQuestsItemFilter;

/**
 * Break a number of blocks.
 */
public class OpenQuestsBreakBlockAsset extends BlockActionQuestAsset {

    public static final BuilderCodec<OpenQuestsBreakBlockAsset> CODEC =
        BuilderCodec.builder(OpenQuestsBreakBlockAsset.class, OpenQuestsBreakBlockAsset::new, BlockActionQuestAsset.BASE_CODEC)
            .append(new KeyedCodec<>("BlockToBreak", OpenQuestsItemFilter.CODEC), (asset, block) -> asset.blockToBreak = block, asset -> asset.blockToBreak)
            .documentation("Filter for blocks that count when broken.")
            .add()
            .documentation("Defines a quest for breaking blocks.")
            .build();

    protected OpenQuestsItemFilter blockToBreak;

    private OpenQuestsBreakBlockAsset() {}

    @Override
    public BreakBlockQuestProgression.Builder builder() {
        return new BreakBlockQuestProgression.Builder(this);
    }

    /**
     * @return the blocks counted, unless a running quest names its own.
     */
    public OpenQuestsItemFilter getBlockToBreak() {
        return blockToBreak;
    }
}
