package com.martelstudios.openquests.extension.quests.gather;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.extension.quests.item.OpenQuestsItemFilter;
import com.martelstudios.openquests.extension.quests.quantity.HeldQuantityQuestAsset;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestAsset;

public class OpenQuestsGatherAsset extends HeldQuantityQuestAsset {

    public static final BuilderCodec<OpenQuestsGatherAsset> CODEC =
        BuilderCodec.builder(OpenQuestsGatherAsset.class, OpenQuestsGatherAsset::new, QuantityQuestAsset.BASE_CODEC)
            .append(new KeyedCodec<>("ItemToGather", OpenQuestsItemFilter.CODEC), (asset, item) -> asset.itemToGather = item, asset -> asset.itemToGather)
            .documentation("Filter for items counted in the player's inventory.")
            .add()
            .documentation("Defines a quest for holding a target quantity of items.")
            .build();

    protected OpenQuestsItemFilter itemToGather;

    private OpenQuestsGatherAsset() {}

    @Override
    public GatherQuestProgression.Builder builder() {
        return new GatherQuestProgression.Builder(this);
    }

    public OpenQuestsItemFilter getItemToGather() {
        return itemToGather;
    }
}
