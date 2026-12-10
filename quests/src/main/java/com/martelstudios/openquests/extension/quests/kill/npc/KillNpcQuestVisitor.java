package com.martelstudios.openquests.extension.quests.kill.npc;

import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.martelstudios.openquests.core.visitors.QuestVisitor;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;

import javax.annotation.Nonnull;
import java.util.UUID;

/**
 * Counts one kill against the killer's quests whose group the victim belongs to.
 */
public class KillNpcQuestVisitor implements QuestVisitor<KillNpcQuestProgression> {

    private final UUID killerId;
    private final NPCComponent victim;

    public KillNpcQuestVisitor(@Nonnull UUID killerId, @Nonnull NPCComponent victim) {
        this.killerId = killerId;
        this.victim = victim;
    }

    @Override
    public void progress(KillNpcQuestProgression quest) {
        if (!quest.getPlayers().contains(killerId)) return;
        if (quest.isOver()) return;
        if (!quest.matchesVictim(victim)) return;

        quest.apply(new QuantityQuestProgression.Add(1));
    }

    @Override
    public Class<KillNpcQuestProgression> getQuestType() {
        return KillNpcQuestProgression.class;
    }

    @Nonnull
    @Override
    public UUID getActorId() {
        return killerId;
    }
}
