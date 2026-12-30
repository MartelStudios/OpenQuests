package com.martelstudios.openquests.extension.quests.loot.npc;

import com.hypixel.hytale.component.AddReason;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.Order;
import com.hypixel.hytale.component.dependency.SystemDependency;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.RefSystem;
import com.hypixel.hytale.component.system.tick.EntityTickingSystem;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathComponent;
import com.hypixel.hytale.server.core.modules.entity.damage.DeathSystems;
import com.hypixel.hytale.server.core.modules.entity.item.ItemComponent;
import com.hypixel.hytale.server.core.modules.entity.item.PickupItemComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.hypixel.hytale.server.npc.systems.NPCDamageSystems;
import com.martelstudios.openquests.core.models.QuestOperation;
import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.core.stores.QuestStoreComponent;
import org.joml.Vector3d;

import javax.annotation.Nonnull;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Sends to the killer the items an NPC drops by itself when a loot step counts them. The game rolls
 * and spawns them as usual: one system notes the corpses right before, the other takes the wanted
 * items as they appear, before anyone can pick them up.
 */
public final class NativeDropSystems {

    private final QuestProgressionService progression;

    /**
     * Each world ticks on a thread of its own, which is what keeps two worlds apart.
     */
    private final ThreadLocal<NativeDropNotes> notes = ThreadLocal.withInitial(NativeDropNotes::new);

    public NativeDropSystems(@Nonnull QuestProgressionService progression) {
        this.progression = progression;
    }

    /**
     * @return the system noting the corpses a player made, before the game drops their loot.
     */
    @Nonnull
    public EntityTickingSystem<EntityStore> corpseSystem() {
        return new CorpseSystem();
    }

    /**
     * @return the system taking the wanted items as they appear.
     */
    @Nonnull
    public RefSystem<EntityStore> itemSystem() {
        return new ItemSystem();
    }

    private static long currentTick(@Nonnull Store<EntityStore> store) {
        return store.getExternalData().getWorld().getTick();
    }

    private final class CorpseSystem extends EntityTickingSystem<EntityStore> {

        private static final Set<Dependency<EntityStore>> DEPENDENCIES = Set.of(
            new SystemDependency<>(Order.AFTER, DeathSystems.TickCorpseRemoval.class),
            new SystemDependency<>(Order.BEFORE, NPCDamageSystems.DropDeathItems.class)
        );

        @Override
        public void tick(float dt, int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer) {
            var victim = chunk.getComponent(index, NPCComponent.getComponentType());
            var death = chunk.getComponent(index, DeathComponent.getComponentType());
            var transform = chunk.getComponent(index, TransformComponent.getComponentType());
            if (victim == null || death == null || transform == null) return;
            if (victim.getRole() == null || victim.getRole().hasDroppedDeathItems()) return;

            Damage deathInfo = death.getDeathInfo();
            if (deathInfo == null || !(deathInfo.getSource() instanceof Damage.EntitySource source)) return;

            notes.get().add(currentTick(store), new NativeDropNotes.Note(victim, source.getRef(), transform.getPosition()));
        }

        @Nonnull
        @Override
        public Query<EntityStore> getQuery() {
            return Query.and(NPCComponent.getComponentType(), TransformComponent.getComponentType(), DeathComponent.getComponentType());
        }

        @Nonnull
        @Override
        public Set<Dependency<EntityStore>> getDependencies() {
            return DEPENDENCIES;
        }
    }

    private final class ItemSystem extends RefSystem<EntityStore> {

        @Override
        public void onEntityAdded(@Nonnull Ref<EntityStore> ref, @Nonnull AddReason reason, @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer) {
            if (reason != AddReason.SPAWN) return;

            var item = store.getComponent(ref, ItemComponent.getComponentType());
            var transform = store.getComponent(ref, TransformComponent.getComponentType());
            if (item == null || transform == null) return;

            ItemStack stack = item.getItemStack();
            if (stack == null || stack.isEmpty()) return;

            NativeDropNotes.Note note = notes.get().find(currentTick(store), transform.getPosition());
            // The killer may have left since the kill, as the loot can wait for the corpse to vanish
            if (note == null || !note.killerRef().isValid()) return;
            if (!deliver(store, note, stack)) return;

            // Marked and followed by its flying copy as the game does, so pickup quests count it too
            item.setRemovedByPlayerPickup(true);
            commandBuffer.removeEntity(ref, RemoveReason.REMOVE);
            commandBuffer.addEntity(ItemComponent.generatePickedUpItem(stack, new Vector3d(transform.getPosition()), commandBuffer, note.killerRef()), AddReason.SPAWN);
        }

        @Override
        public void onEntityRemove(@Nonnull Ref<EntityStore> ref, @Nonnull RemoveReason reason, @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer) {}

        /**
         * Leaves out the flying copies: one appears where its item did, and would be given over again.
         */
        @Nonnull
        @Override
        public Query<EntityStore> getQuery() {
            return Query.and(ItemComponent.getComponentType(), TransformComponent.getComponentType(), Query.not(PickupItemComponent.getComponentType()));
        }
    }

    /**
     * Gives the stack whole and counts it on every step still wanting it, each up to its need.
     *
     * @return whether the killer got the items; they stay on the ground otherwise.
     */
    private boolean deliver(@Nonnull Store<EntityStore> store, @Nonnull NativeDropNotes.Note note, @Nonnull ItemStack stack) {
        var killer = store.getComponent(note.killerRef(), PlayerRef.getComponentType());
        var killerQuests = store.getComponent(note.killerRef(), QuestStoreComponent.getComponentType());
        if (killer == null || killerQuests == null) return false;

        var collect = new LootNpcCollectVisitor(killer.getUuid(), quest -> quest.nativeEntry(note.victim(), stack.getItemId()));
        progression.progress(collect, killerQuests.getQuestIds());
        if (collect.getFound().isEmpty()) return false;
        if (!LootDelivery.give(store, note.victim(), note.killerRef(), stack)) return false;

        Map<UUID, List<QuestOperation<? super LootNpcQuestProgression>>> operations = new HashMap<>();
        for (var found : collect.getFound()) {
            operations.put(found.quest().getId(), LootRoll.outcome(found.entry(), found.quest().getRemaining(), stack.getQuantity(), true));
        }

        progression.progress(new LootNpcCreditVisitor(killer.getUuid(), operations), killerQuests.getQuestIds());
        return true;
    }
}
