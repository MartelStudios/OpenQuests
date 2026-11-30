package com.martelstudios.openquests.livingworldquests.quests.rewardspaid;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.core.Message;
import com.martelstudios.openquests.livingworldquests.quests.LweQuestProgression;
import com.martelstudios.openquests.livingworldquests.run.RewardShare;
import com.martelstudios.openquests.livingworldquests.spec.AnyValue;

/** Counts matching moments to collect personal reward shares. */
public class RewardsPaidQuestProgression extends LweQuestProgression<RewardsPaidQuestProgression> {

    public static final BuilderCodec<RewardsPaidQuestProgression> CODEC =
        BuilderCodec.builder(RewardsPaidQuestProgression.class, RewardsPaidQuestProgression::new, LweQuestProgression.BASE_CODEC)
            .documentation("Stores progress for the rewards paid objective.")
            .build();

    /** Restores the specialized filters from the registered asset. */
    @Override
    public LivingWorldQuestsRewardsPaidQuestAsset getAsset() {
        return (LivingWorldQuestsRewardsPaidQuestAsset) super.getAsset();
    }

    /** Determines whether this moment contributes to the selected objective. */
    public boolean accepts(RewardShare moment) {
        var asset = getAsset();
        return eventSpec().matchesId(moment.eventId()) && AnyValue.matches(asset.getSource(), moment.source())
            && (AnyValue.isAny(asset.getItem()) || moment.items().stream()
                .anyMatch(item -> item.count() > 0 && AnyValue.matches(asset.getItem(), item.itemId())));
    }

    /** Gives the journal a default when the author supplies no title. */
    @Override
    public Message getDefaultTitle() {
        return eventTitle("livingworldquests.quest.default.rewards-paid");
    }
}
