package com.martelstudios.openquests.extension.quests.pickupitem;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.extension.quests.item.ItemExchangeQuestAsset;
import com.martelstudios.openquests.extension.quests.item.OpenQuestsItemFilter;

/**
 * Pick up a quantity of an item, off the ground or by hand.
 */
public class OpenQuestsPickupItemAsset extends ItemExchangeQuestAsset {

    public static final BuilderCodec<OpenQuestsPickupItemAsset> CODEC =
        BuilderCodec.builder(OpenQuestsPickupItemAsset.class, OpenQuestsPickupItemAsset::new, ItemExchangeQuestAsset.BASE_CODEC)
            .append(new KeyedCodec<>("ItemToPickup", OpenQuestsItemFilter.CODEC), (asset, item) -> asset.itemToPickup = item, asset -> asset.itemToPickup)
            .documentation("Filter for items that count when picked up.")
            .add()
            .documentation("Defines a quest for picking up items.")
            .build();

    protected OpenQuestsItemFilter itemToPickup;

    private OpenQuestsPickupItemAsset() {}

    @Override
    public PickupItemQuestProgression.Builder builder() {
        return new PickupItemQuestProgression.Builder(this);
    }

    /**
     * @return the items counted, unless a running quest names its own.
     */
    public OpenQuestsItemFilter getItemToPickup() {
        return itemToPickup;
    }
}
