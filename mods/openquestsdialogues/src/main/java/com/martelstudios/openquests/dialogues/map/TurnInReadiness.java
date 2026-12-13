package com.martelstudios.openquests.dialogues.map;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.dialogues.quests.deliver.DeliverQuestProgression;
import com.martelstudios.openquests.dialogues.quests.deliver.Deliveries;

import javax.annotation.Nonnull;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Tells whether a player can hand a running quest in now: its step is reached and, for a delivery,
 * F on its target would hand something over.
 */
final class TurnInReadiness {

    private TurnInReadiness() {}

    /**
     * Read on the player's world thread, where their inventory may be read; elsewhere a delivery is not ready.
     */
    @Nonnull
    static Predicate<AbstractQuestProgression<?>> of(@Nonnull UUID playerId) {
        PlayerRef player = Universe.get().getPlayer(playerId);
        Ref<EntityStore> ref = player == null ? null : player.getReference();
        return quest -> {
            if (!quest.allowsProgress(playerId)) return false;
            if (!(quest instanceof DeliverQuestProgression delivery)) return true;
            return delivery.getAsset() != null && ref != null && ref.isValid() && ref.getStore().isInThread() && Deliveries.ready(delivery, ref.getStore(), ref);
        };
    }

    /**
     * @return whether the player holds a running delivery, whose readiness their inventory decides.
     */
    static boolean delivering(@Nonnull QuestProgressionService progression, @Nonnull UUID playerId) {
        for (UUID questId : progression.getQuestIdsForType(DeliverQuestProgression.class)) {
            if (progression.getLiveQuest(questId) instanceof DeliverQuestProgression quest && !quest.isOver() && quest.getPlayers().contains(playerId)) return true;
        }
        return false;
    }
}
