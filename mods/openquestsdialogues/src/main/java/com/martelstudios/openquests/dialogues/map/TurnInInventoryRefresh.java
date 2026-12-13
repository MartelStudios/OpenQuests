package com.martelstudios.openquests.dialogues.map;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.server.core.event.events.ecs.InventoryChangeEvent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Recomputes the markers of a player holding a delivery whenever their inventory changes, since
 * what they carry turns its turn-in icon golden or grey.
 */
final class TurnInInventoryRefresh extends EntityEventSystem<EntityStore, InventoryChangeEvent> {

    private final Predicate<UUID> delivering;
    private final Consumer<UUID> invalidate;

    /**
     * @param delivering whether a player holds a running delivery.
     * @param invalidate has a player's markers computed again.
     */
    TurnInInventoryRefresh(@Nonnull Predicate<UUID> delivering, @Nonnull Consumer<UUID> invalidate) {
        super(InventoryChangeEvent.class);
        this.delivering = delivering;
        this.invalidate = invalidate;
    }

    @Override
    public void handle(int index, @Nonnull ArchetypeChunk<EntityStore> chunk, @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commandBuffer, @Nonnull InventoryChangeEvent event) {
        PlayerRef player = store.getComponent(chunk.getReferenceTo(index), PlayerRef.getComponentType());
        if (player != null && delivering.test(player.getUuid())) invalidate.accept(player.getUuid());
    }

    @Nullable
    @Override
    public Query<EntityStore> getQuery() {
        return PlayerRef.getComponentType();
    }
}
