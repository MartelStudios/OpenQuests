package com.martelstudios.openquests.extension.quests.craft;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.extension.quests.item.OpenQuestsItemFilter;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestAsset;

/**
 * Craft a quantity of an item, whatever the recipe that produces it.
 */
public class OpenQuestsCraftAsset extends QuantityQuestAsset {

    public static final BuilderCodec<OpenQuestsCraftAsset> CODEC =
        BuilderCodec.builder(OpenQuestsCraftAsset.class, OpenQuestsCraftAsset::new, QuantityQuestAsset.BASE_CODEC)
                    .append(new KeyedCodec<>("ItemToCraft", OpenQuestsItemFilter.CODEC), (asset, item) -> asset.itemToCraft = item, asset -> asset.itemToCraft)
                    .documentation("Filter for crafting outputs that count, regardless of the recipe used.")
                    .add()
                    .documentation("Defines a quest for crafting items.")
                    .build();

    protected OpenQuestsItemFilter itemToCraft;

    private OpenQuestsCraftAsset() {}

    @Override
    public CraftQuestProgression.Builder builder() {
        return new CraftQuestProgression.Builder(this);
    }

    public OpenQuestsItemFilter getItemToCraft() {
        return itemToCraft;
    }
}
