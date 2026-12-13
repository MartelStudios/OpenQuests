package com.martelstudios.openquests.extension.quests.hit.npc;

import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.martelstudios.openquests.core.visitors.QuestVisitor;
import com.martelstudios.openquests.extension.quests.quantity.QuantityQuestProgression;

import javax.annotation.Nonnull;
import java.util.UUID;

/**
 * Counts one hit against the attacker's quests whose group the victim belongs to.
 */
public class HitNpcQuestVisitor implements QuestVisitor<HitNpcQuestProgression> {

    private final UUID attackerId;
    private final NPCComponent victim;

    public HitNpcQuestVisitor(@Nonnull UUID attackerId, @Nonnull NPCComponent victim) {
        this.attackerId = attackerId;
        this.victim = victim;
    }

    @Override
    public void progress(HitNpcQuestProgression quest) {
        if (!quest.getPlayers().contains(attackerId)) return;
        if (quest.isOver()) return;
        if (!quest.matchesVictim(victim)) return;

        quest.apply(new QuantityQuestProgression.Add(1));
    }

    @Override
    public Class<HitNpcQuestProgression> getQuestType() {
        return HitNpcQuestProgression.class;
    }

    @Nonnull
    @Override
    public UUID getActorId() {
        return attackerId;
    }
}
