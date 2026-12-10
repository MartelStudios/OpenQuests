package com.martelstudios.openquests.extension.quests.useentity;

import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.martelstudios.openquests.core.visitors.QuestVisitor;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;

import javax.annotation.Nonnull;
import java.util.UUID;

/**
 * Counts one interaction against the quests whose group the used entity belongs to.
 */
public class UseEntityQuestVisitor implements QuestVisitor<UseEntityQuestProgression> {

    private final UUID playerId;
    private final NPCComponent target;

    public UseEntityQuestVisitor(@Nonnull UUID playerId, @Nonnull NPCComponent target) {
        this.playerId = playerId;
        this.target = target;
    }

    @Override
    public void progress(UseEntityQuestProgression quest) {
        if (!quest.getPlayers().contains(playerId)) return;
        if (quest.isOver()) return;
        if (!quest.matchesTarget(target)) return;

        quest.apply(new QuantityQuestProgression.Add(1));
    }

    @Override
    public Class<UseEntityQuestProgression> getQuestType() {
        return UseEntityQuestProgression.class;
    }

    @Nonnull
    @Override
    public UUID getActorId() {
        return playerId;
    }
}
