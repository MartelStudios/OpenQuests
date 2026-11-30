package com.martelstudios.openquests.livingworldquests.quests.rewardspaid;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.openquests.livingworldquests.quests.LivingWorldQuestsQuestAsset;
import com.martelstudios.openquests.livingworldquests.quests.LweQuestProgression;
import com.martelstudios.openquests.livingworldquests.spec.AnyValue;

/** Lets authors ask players to collect personal reward shares. */
public final class LivingWorldQuestsRewardsPaidQuestAsset extends LivingWorldQuestsQuestAsset {

    public static final BuilderCodec<LivingWorldQuestsRewardsPaidQuestAsset> CODEC =
        BuilderCodec.builder(LivingWorldQuestsRewardsPaidQuestAsset.class, LivingWorldQuestsRewardsPaidQuestAsset::new, LivingWorldQuestsQuestAsset.BASE_CODEC)
            .append(new KeyedCodec<>("Source", Codec.STRING), (asset, value) -> asset.source = value, asset -> asset.source)
            .documentation("Payout source to count, defaulting to ALL.")
            .add()
            .append(new KeyedCodec<>("Item", Codec.STRING), (asset, value) -> asset.item = value, asset -> asset.item)
            .documentation("Item ID required in the payout, defaulting to ALL.")
            .add()
            .documentation("Defines an objective to collect personal reward shares.")
            .build();

    private String source = AnyValue.ALL;
    private String item = AnyValue.ALL;

    private LivingWorldQuestsRewardsPaidQuestAsset() {}

    /** Creates an instance that shares the asset's filters by default. */
    @Override
    public LweQuestProgression.Builder<RewardsPaidQuestProgression, ?> builder() {
        return LweQuestProgression.Builder.of(new RewardsPaidQuestProgression(), getId());
    }

    /** Shares the source filter with quest matching. */
    public String getSource() {
        return source;
    }

    /** Shares the item filter with quest matching. */
    public String getItem() {
        return item;
    }
}
