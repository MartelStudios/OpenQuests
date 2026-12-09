package com.martelstudios.openquests.extension.quests.dropitem;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.extension.quests.item.ItemExchangeQuestAsset;
import com.martelstudios.openquests.extension.quests.item.OpenQuestsItemFilter;

/**
 * Throw a quantity of an item out of the inventory.
 */
public class OpenQuestsDropItemAsset extends ItemExchangeQuestAsset {

    public static final BuilderCodec<OpenQuestsDropItemAsset> CODEC =
        BuilderCodec.builder(OpenQuestsDropItemAsset.class, OpenQuestsDropItemAsset::new, ItemExchangeQuestAsset.BASE_CODEC)
            .append(new KeyedCodec<>("ItemToDrop", OpenQuestsItemFilter.CODEC), (asset, item) -> asset.itemToDrop = item, asset -> asset.itemToDrop)
            .documentation("Filter for items that count when thrown from the inventory.")
            .add()
            .documentation("Defines a quest for dropping items from the inventory.")
            .build();

    protected OpenQuestsItemFilter itemToDrop;

    private OpenQuestsDropItemAsset() {}

    @Override
    public DropItemQuestProgression.Builder builder() {
        return new DropItemQuestProgression.Builder(this);
    }

    /**
     * @return the items counted, unless a running quest names its own.
     */
    public OpenQuestsItemFilter getItemToDrop() {
        return itemToDrop;
    }
}
