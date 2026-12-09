package com.martelstudios.openquests.extension.quests.craft;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.extension.quests.item.OpenQuestsItemFilter;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class CraftQuestProgression extends QuantityQuestProgression<CraftQuestProgression> {

    public static final BuilderCodec<CraftQuestProgression> CODEC = BuilderCodec.builder(CraftQuestProgression.class, CraftQuestProgression::new, QuantityQuestProgression.BASE_CODEC)
                                                                                .append(new KeyedCodec<>("ItemToCraft", OpenQuestsItemFilter.CODEC), (quest, item) -> quest.itemToCraft = item, quest -> quest.itemToCraft)
                                                                                .documentation("Overrides the item filter for this instance, falling back to the asset when omitted.")
                                                                                .add()
                                                                                .documentation("Stores progress for a quest about crafting items.")
                                                                                .build();

    /**
     * Overrides the asset's item for this instance alone.
     */
    @Nullable
    private OpenQuestsItemFilter itemToCraft;

    @Override
    public OpenQuestsCraftAsset getAsset() {
        return (OpenQuestsCraftAsset) super.getAsset();
    }

    /**
     * @return this instance's item if one was set on it, the asset's otherwise.
     */
    @Nonnull
    public OpenQuestsItemFilter getItemToCraft() {
        return itemToCraft != null ? itemToCraft : getAsset().getItemToCraft();
    }

    protected CraftQuestProgression() {}

    /**
     * Sets up a craft quest, whose item can be overridden for that quest alone.
     */
    public static final class Builder extends QuantityQuestProgression.Builder<CraftQuestProgression, Builder> {
        Builder(@Nonnull OpenQuestsCraftAsset asset) {
            super(new CraftQuestProgression(), asset.getId());
        }

        /**
         * Overrides the asset's item for this quest alone.
         */
        public Builder itemToCraft(@Nullable OpenQuestsItemFilter itemToCraft) {
            quest().itemToCraft = itemToCraft;
            return this;
        }
    }

    @Nonnull
    @Override
    public Message getDefaultTitle() {
        var asset = getAsset();
        if (asset == null || getItemToCraft() == null) return super.getDefaultTitle();

        return countedTitle("openquests.quest.default.craft", getItemToCraft());
    }
}
