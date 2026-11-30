package com.martelstudios.openquests.livingworldquests.quests.playeraction;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.server.core.Message;
import com.martelstudios.openquests.livingworldquests.quests.LweQuestProgression;
import com.martelstudios.openquests.livingworldquests.run.PlayerAction;

/** Counts matching moments to perform a personal event action. */
public class PlayerActionQuestProgression extends LweQuestProgression<PlayerActionQuestProgression> {

    public static final BuilderCodec<PlayerActionQuestProgression> CODEC =
        BuilderCodec.builder(PlayerActionQuestProgression.class, PlayerActionQuestProgression::new, LweQuestProgression.BASE_CODEC)
            .documentation("Stores progress for the player action objective.")
            .build();

    /** Restores the specialized filters from the registered asset. */
    @Override
    public LivingWorldQuestsPlayerActionQuestAsset getAsset() {
        return (LivingWorldQuestsPlayerActionQuestAsset) super.getAsset();
    }

    /** Determines whether this moment contributes to the selected objective. */
    public boolean accepts(PlayerAction moment) {
        var action = getAsset().getAction();
        return eventSpec().test(moment.run()) && (action == null || action == moment.action());
    }

    /** Gives the journal a default when the author supplies no title. */
    @Override
    public Message getDefaultTitle() {
        return eventTitle("livingworldquests.quest.default.player-action");
    }
}
