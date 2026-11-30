package com.martelstudios.openquests.livingworldquests.quests.playeraction;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.codecs.EnumCodec;
import com.martelstudios.openquests.livingworldquests.quests.LivingWorldQuestsQuestAsset;
import com.martelstudios.openquests.livingworldquests.quests.LweQuestProgression;
import com.martelstudios.openquests.livingworldquests.run.PlayerActionKind;

/** Lets authors ask players to perform a personal event action. */
public final class LivingWorldQuestsPlayerActionQuestAsset extends LivingWorldQuestsQuestAsset {

    public static final BuilderCodec<LivingWorldQuestsPlayerActionQuestAsset> CODEC =
        BuilderCodec.builder(LivingWorldQuestsPlayerActionQuestAsset.class, LivingWorldQuestsPlayerActionQuestAsset::new, LivingWorldQuestsQuestAsset.BASE_CODEC)
            .append(new KeyedCodec<>("Action", new EnumCodec<>(PlayerActionKind.class)), (asset, value) -> asset.action = value, asset -> asset.action)
            .documentation("Personal action to count, with omission accepting any supported action.")
            .add()
            .documentation("Defines an objective to perform a personal event action.")
            .build();

    private PlayerActionKind action;

    private LivingWorldQuestsPlayerActionQuestAsset() {}

    /** Creates an instance that shares the asset's filters by default. */
    @Override
    public LweQuestProgression.Builder<PlayerActionQuestProgression, ?> builder() {
        return LweQuestProgression.Builder.of(new PlayerActionQuestProgression(), getId());
    }

    /** Shares the action filter with quest matching. */
    public PlayerActionKind getAction() {
        return action;
    }
}
