package com.martelstudios.openquests.extension.quests.dropitem;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.core.Message;
import com.martelstudios.openquests.extension.quests.item.ItemExchange;
import com.martelstudios.openquests.extension.quests.item.ItemExchangeQuestProgression;
import com.martelstudios.openquests.extension.quests.item.OpenQuestsItemFilter;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class DropItemQuestProgression extends ItemExchangeQuestProgression<DropItemQuestProgression> {

    public static final BuilderCodec<DropItemQuestProgression> CODEC = BuilderCodec.builder(DropItemQuestProgression.class, DropItemQuestProgression::new, ItemExchangeQuestProgression.BASE_CODEC)
                                                                              .append(new KeyedCodec<>("ItemToDrop", OpenQuestsItemFilter.CODEC), (quest, item) -> quest.itemToDrop = item, quest -> quest.itemToDrop)
                                                                              .documentation("Overrides the item filter for this instance, falling back to the asset when omitted.")
                                                                              .add()
                                                                              .documentation("Stores progress for a quest about dropping items from the inventory.")
                                                                              .build();

    @Nullable
    private OpenQuestsItemFilter itemToDrop;

    @Override
    public OpenQuestsDropItemAsset getAsset() {
        return (OpenQuestsDropItemAsset) super.getAsset();
    }

    /**
     * @return this instance's item if one was set on it, the asset's otherwise.
     */
    @Nonnull
    public OpenQuestsItemFilter getItemToDrop() {
        return itemToDrop != null ? itemToDrop : getAsset().getItemToDrop();
    }

    protected DropItemQuestProgression() {}

    /**
     * Sets up a drop quest, whose item can be overridden for that quest alone.
     */
    public static final class Builder extends QuantityQuestProgression.Builder<DropItemQuestProgression, Builder> {
        Builder(@Nonnull OpenQuestsDropItemAsset asset) {
            super(new DropItemQuestProgression(), asset.getId());
        }

        /**
         * Overrides the asset's item for this quest alone.
         */
        public Builder itemToDrop(@Nullable OpenQuestsItemFilter itemToDrop) {
            quest().itemToDrop = itemToDrop;
            return this;
        }
    }

    @Nonnull
    @Override
    public OpenQuestsItemFilter getItemFilter() {
        return getItemToDrop();
    }

    @Override
    protected boolean counts(@Nonnull ItemExchange exchange) {
        return exchange == ItemExchange.THROW;
    }

    @Nonnull
    @Override
    public Message getDefaultTitle() {
        var asset = getAsset();
        if (asset == null || getItemToDrop() == null) return super.getDefaultTitle();

        return countedTitle("openquests.quest.default.drop", getItemToDrop());
    }
}
