package com.martelstudios.openquests.dialogues.map;

import com.hypixel.hytale.component.AddReason;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.component.Resource;
import com.hypixel.hytale.component.ResourceType;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.DelayedSystem;
import com.hypixel.hytale.component.system.RefSystem;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.opendialogues.OpenDialoguesPlugin;
import com.martelstudios.opendialogues.characters.runtime.CharacterPositions;
import com.martelstudios.openquests.dialogues.map.OverheadMarkerKinds.Kind;

import javax.annotation.Nonnull;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

/** Refreshes each player's overhead quest marker decisions on their world thread. */
public final class OpenQuestsDialoguesOverheadMarkers extends DelayedSystem<EntityStore> {
    private final Function<UUID, Set<UUID>> offers;
    private final Function<UUID, Set<UUID>> npcTurnIns;
    private final Function<UUID, Set<String>> characterTurnIns;
    private final ResourceType<EntityStore, OpenQuestsDialoguesMarkerCache> cacheType;
    private final OpenQuestsDialoguesMarkerEntities entities;

    private OpenQuestsDialoguesOverheadMarkers(Function<UUID, Set<UUID>> offers, Function<UUID, Set<UUID>> npcTurnIns,
                                              Function<UUID, Set<String>> characterTurnIns,
                                              ResourceType<EntityStore, OpenQuestsDialoguesMarkerCache> cacheType,
                                              OpenQuestsDialoguesMarkerEntities entities) {
        super(1.0f);
        this.offers = offers;
        this.npcTurnIns = npcTurnIns;
        this.characterTurnIns = characterTurnIns;
        this.cacheType = cacheType;
        this.entities = entities;
    }

    /** Installs per-viewer markers using the map's existing quest status providers. */
    public static void register(JavaPlugin plugin, QuestOfferMarkers offers, TurnInMarkers turnIns) {
        var registry = plugin.getEntityStoreRegistry();
        var cacheType = registry.registerResource(OpenQuestsDialoguesMarkerCache.class, OpenQuestsDialoguesMarkerCache::new);
        var markerType = registry.registerComponent(OpenQuestsDialoguesOverheadMarker.class, () -> {
            throw new IllegalStateException("An overhead marker requires an NPC and kind");
        });
        var entities = new OpenQuestsDialoguesMarkerEntities(markerType, registry.registerResource(
            OpenQuestsDialoguesMarkerEntities.OpenQuestsDialoguesMarkerPairs.class,
            OpenQuestsDialoguesMarkerEntities.OpenQuestsDialoguesMarkerPairs::new));
        registry.registerSystem(new OpenQuestsDialoguesOverheadMarkers(player -> offers.npcStatusesFor(player).keySet(),
            player -> TurnInMarkers.ready(turnIns.npcStatusesFor(player)), player -> TurnInMarkers.ready(turnIns.statusesFor(player)),
            cacheType, entities));
        registry.registerSystem(entities);
        registry.registerSystem(new OpenQuestsDialoguesMarkerVisibility(markerType, cacheType));
        registry.registerSystem(new OpenQuestsDialoguesForgetPlayerMarkers(cacheType));
    }

    /** Refreshes the world cache and reconciles the required model pairs. */
    @Override
    public void delayedTick(float dt, int systemIndex, @Nonnull Store<EntityStore> store) {
        World world = store.getExternalData().getWorld();
        var cache = store.getResource(cacheType);
        cache.players.clear();
        if (!world.getPlayerRefs().isEmpty()) {
            var positions = OpenDialoguesPlugin.get().getCharacterPositions().positions(store).view();
            for (PlayerRef player : world.getPlayerRefs()) {
                var ref = player.getReference();
                if (ref == null || !ref.isValid() || ref.getStore() != store) continue;
                UUID playerId = player.getUuid();
                Set<UUID> turnIns = new HashSet<>(npcTurnIns.apply(playerId));
                for (String characterId : characterTurnIns.apply(playerId)) {
                    for (CharacterPositions.Spot spot : positions.getOrDefault(characterId, Set.of())) {
                        turnIns.add(spot.npc());
                    }
                }
                cache.players.put(playerId, OverheadMarkerKinds.resolve(offers.apply(playerId), turnIns));
            }
        }
        entities.reconcile(store, cache.requiredNpcs());
    }

    static final class OpenQuestsDialoguesMarkerCache implements Resource<EntityStore> {
        final Map<UUID, Map<UUID, Kind>> players = new HashMap<>();

        Set<UUID> requiredNpcs() {
            Set<UUID> required = new HashSet<>();
            for (Map<UUID, Kind> kinds : players.values()) required.addAll(kinds.keySet());
            return required;
        }

        /** Starts with an empty cache in a cloned world. */
        @Override
        public OpenQuestsDialoguesMarkerCache clone() {
            return new OpenQuestsDialoguesMarkerCache();
        }
    }

    private static final class OpenQuestsDialoguesForgetPlayerMarkers extends RefSystem<EntityStore> {
        private final ResourceType<EntityStore, OpenQuestsDialoguesMarkerCache> cacheType;

        private OpenQuestsDialoguesForgetPlayerMarkers(ResourceType<EntityStore, OpenQuestsDialoguesMarkerCache> cacheType) {
            this.cacheType = cacheType;
        }

        /** Watches the player entity so leaving the world also clears its decision. */
        @Override
        @Nonnull
        public Query<EntityStore> getQuery() {
            return PlayerRef.getComponentType();
        }

        /** The periodic refresh computes decisions for arriving players. */
        @Override
        public void onEntityAdded(@Nonnull Ref<EntityStore> ref, @Nonnull AddReason reason,
                                  @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commands) {
        }

        /** Forgets a player on disconnect or world transfer. */
        @Override
        public void onEntityRemove(@Nonnull Ref<EntityStore> ref, @Nonnull RemoveReason reason,
                                   @Nonnull Store<EntityStore> store, @Nonnull CommandBuffer<EntityStore> commands) {
            var player = commands.getComponent(ref, PlayerRef.getComponentType());
            store.getResource(cacheType).players.remove(player.getUuid());
        }
    }
}
