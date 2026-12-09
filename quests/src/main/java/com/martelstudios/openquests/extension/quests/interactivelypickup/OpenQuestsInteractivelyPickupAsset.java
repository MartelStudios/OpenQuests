package com.martelstudios.openquests.extension.quests.interactivelypickup;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.extension.quests.item.OpenQuestsItemFilter;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestAsset;

public class OpenQuestsInteractivelyPickupAsset extends QuantityQuestAsset {

    public static final BuilderCodec<OpenQuestsInteractivelyPickupAsset> CODEC =
        BuilderCodec.builder(OpenQuestsInteractivelyPickupAsset.class, OpenQuestsInteractivelyPickupAsset::new, QuantityQuestAsset.BASE_CODEC)
            .append(new KeyedCodec<>("ItemToPickup", OpenQuestsItemFilter.CODEC), (asset, item) -> asset.itemToPickup = item, asset -> asset.itemToPickup)
            .documentation("Filter for items picked up through a harvest interaction.")
            .add()
            .documentation("Defines a quest for harvesting items through an interaction.")
            .build();

    protected OpenQuestsItemFilter itemToPickup;

    private OpenQuestsInteractivelyPickupAsset() {}

    @Override
    public InteractivelyPickupQuestProgression.Builder builder() {
        return new InteractivelyPickupQuestProgression.Builder(this);
    }

    public OpenQuestsItemFilter getItemToPickup() {
        return itemToPickup;
    }
}
