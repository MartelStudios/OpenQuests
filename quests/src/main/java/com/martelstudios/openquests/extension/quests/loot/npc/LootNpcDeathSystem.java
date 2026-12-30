package com.martelstudios.openquests.extension.quests.loot.npc;

import com.hypixel.hytale.component.AddReason;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.item.ItemComponent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.martelstudios.openquests.core.models.QuestOperation;
import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.core.stores.QuestStoreComponent;
import com.martelstudios.openquests.extension.quests.kill.KillDeathSystem;
import org.joml.Vector3d;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Drops the items loot steps want when an NPC dies to a player: one roll per item, straight into
 * the killer's inventory, so nobody else can take it and nothing is left lying to hoard.
 */
public class LootNpcDeathSystem extends KillDeathSystem {

    private final QuestProgressionService progression;

    public LootNpcDeathSystem(@Nonnull QuestProgressionService progression) {
        this.progression = progression;
    }

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() {
        return Query.and(NPCComponent.getComponentType());
    }

    @Override
    protected void onKill(@Nonnull Store<EntityStore> store, @Nonnull Ref<EntityStore> victimRef, @Nonnull Ref<EntityStore> killerRef, @Nonnull UUID killerId, @Nonnull QuestStoreComponent killerQuests) {
        var victim = store.getComponent(victimRef, NPCComponent.getComponentType());
        if (victim == null) return;

        var collect = new LootNpcCollectVisitor(killerId, quest -> quest.rollingEntry(victim));
        progression.progress(collect, killerQuests.getQuestIds());
        if (collect.getFound().isEmpty()) return;

        Map<String, List<LootNpcCollectVisitor.Found>> byItem = new LinkedHashMap<>();
        for (var found : collect.getFound()) byItem.computeIfAbsent(found.quest().getAsset().getItemId(), id -> new ArrayList<>()).add(found);

        Map<UUID, List<QuestOperation<? super LootNpcQuestProgression>>> operations = new HashMap<>();
        for (var entry : byItem.entrySet()) {
            List<LootRoll.Candidate> candidates = new ArrayList<>();
            for (var found : entry.getValue()) {
                OpenQuestsLootNpcDrop drop = found.quest().getAsset().getDrops()[found.entry()];
                candidates.add(new LootRoll.Candidate(found.quest().getRemaining(), drop.getChance(), drop.getMin(), drop.getMax(), found.quest().getMisses(found.entry()), drop.getGuaranteedAfter()));
            }

            int quantity = LootRoll.roll(candidates, ThreadLocalRandom.current());
            boolean received = quantity > 0 && give(store, victimRef, victim, killerRef, new ItemStack(entry.getKey(), quantity));

            for (var found : entry.getValue()) {
                var outcome = LootRoll.outcome(found.entry(), found.quest().getRemaining(), quantity, received);
                if (!outcome.isEmpty()) operations.computeIfAbsent(found.quest().getId(), id -> new ArrayList<>()).addAll(outcome);
            }
        }

        progression.progress(new LootNpcCreditVisitor(killerId, operations), killerQuests.getQuestIds());
    }

    /**
     * Shows the items flying from the corpse once given; the flying copy is only a sight, the game
     * never hands it over.
     *
     * @return whether the killer got the items.
     */
    private static boolean give(@Nonnull Store<EntityStore> store, @Nonnull Ref<EntityStore> victimRef, @Nonnull NPCComponent victim, @Nonnull Ref<EntityStore> killerRef, @Nonnull ItemStack stack) {
        if (!LootDelivery.give(store, victim, killerRef, stack)) return false;

        TransformComponent corpse = store.getComponent(victimRef, TransformComponent.getComponentType());
        if (corpse == null) return true;

        Vector3d from = new Vector3d(corpse.getPosition());
        // Entities cannot be added while a system runs, so the sight waits for the end of the tick
        store.getExternalData().getWorld().execute(() -> {
            if (killerRef.isValid()) store.addEntity(ItemComponent.generatePickedUpItem(stack, from, store, killerRef), AddReason.SPAWN);
        });
        return true;
    }
}
