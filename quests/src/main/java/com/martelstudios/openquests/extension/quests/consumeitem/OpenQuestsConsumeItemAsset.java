package com.martelstudios.openquests.extension.quests.consumeitem;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.extension.quests.item.OpenQuestsItemFilter;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestAsset;

/**
 * Eat or drink a quantity of an item.
 */
public class OpenQuestsConsumeItemAsset extends QuantityQuestAsset {

    public static final BuilderCodec<OpenQuestsConsumeItemAsset> CODEC =
        BuilderCodec.builder(OpenQuestsConsumeItemAsset.class, OpenQuestsConsumeItemAsset::new, QuantityQuestAsset.BASE_CODEC)
                    .append(new KeyedCodec<>("ItemToConsume", OpenQuestsItemFilter.CODEC), (asset, item) -> asset.itemToConsume = item, asset -> asset.itemToConsume)
                    .documentation("Filter for items that count when consumed.")
                    .add()
                    .documentation("Defines a quest for consuming items.")
                    .build();

    protected OpenQuestsItemFilter itemToConsume;

    private OpenQuestsConsumeItemAsset() {}

    @Override
    public ConsumeItemQuestProgression.Builder builder() {
        return new ConsumeItemQuestProgression.Builder(this);
    }

    public OpenQuestsItemFilter getItemToConsume() {
        return itemToConsume;
    }
}
