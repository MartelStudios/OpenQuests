package com.martelstudios.openquests.extension.quests.hit.npc;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.SystemGroup;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageEventSystem;
import com.hypixel.hytale.server.core.modules.entity.damage.DamageModule;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.core.stores.QuestStoreComponent;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Progresses the attacker's {@link HitNpcQuestProgression} quests for each hit an NPC takes, in melee
 * or by projectile, landed or blocked.
 */
public class HitNpcDamageSystem extends DamageEventSystem {

    private final QuestProgressionService progression;

    public HitNpcDamageSystem(@Nonnull QuestProgressionService progression) {
        this.progression = progression;
    }

    /**
     * The inspect group runs after the filters: a guarded hit carries its blocked mark, and a cancelled
     * one never arrives.
     */
    @Nullable
    @Override
    public SystemGroup<EntityStore> getGroup() {
        return DamageModule.get().getInspectDamageGroup();
    }

    @Nonnull
    @Override
    public Query<EntityStore> getQuery() {
        return NPCComponent.getComponentType();
    }

    @Override
    public void handle(int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer, @Nonnull Damage damage) {
        HitOutcome outcome = HitOutcome.of(damage);
        if (outcome == null) return;
        // A projectile source is an entity source whose ref is the shooter
        if (!(damage.getSource() instanceof Damage.EntitySource entitySource)) return;

        Ref<EntityStore> attackerRef = entitySource.getRef();
        if (!attackerRef.isValid()) return;

        var attacker = store.getComponent(attackerRef, PlayerRef.getComponentType());
        var attackerQuests = store.getComponent(attackerRef, QuestStoreComponent.getComponentType());
        var victim = chunk.getComponent(index, NPCComponent.getComponentType());
        if (attacker == null || attackerQuests == null || victim == null) return;

        // The item held on impact: a projectile counts what the shooter holds when it lands
        ItemStack weapon = InventoryComponent.getItemInHand(store, attackerRef);
        String weaponId = ItemStack.isEmpty(weapon) ? null : weapon.getItemId();

        progression.progress(new HitNpcQuestVisitor(attacker.getUuid(), victim, outcome, weaponId), attackerQuests.getQuestIds());
    }
}
