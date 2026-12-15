package com.martelstudios.openquests.dialogues.map;

import com.hypixel.hytale.component.AddReason;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.component.Resource;
import com.hypixel.hytale.component.ResourceType;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.dependency.Dependency;
import com.hypixel.hytale.component.dependency.Order;
import com.hypixel.hytale.component.dependency.SystemDependency;
import com.hypixel.hytale.component.system.tick.TickingSystem;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.protocol.AnimationSlot;
import com.hypixel.hytale.server.core.asset.type.model.config.Model;
import com.hypixel.hytale.server.core.asset.type.model.config.ModelAsset;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.modules.entity.component.ActiveAnimationComponent;
import com.hypixel.hytale.server.core.modules.entity.component.Intangible;
import com.hypixel.hytale.server.core.modules.entity.component.ModelComponent;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.tracker.EntityTrackerSystems;
import com.hypixel.hytale.server.core.modules.entity.tracker.NetworkId;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.opendialogues.OpenDialoguesPlugin;
import com.martelstudios.openquests.dialogues.map.OverheadMarkerKinds.Kind;
import org.joml.Vector3d;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Keeps one pair of transient quest marker models above each required NPC. */
final class OpenQuestsDialoguesMarkerEntities extends TickingSystem<EntityStore> {
    private static final Map<Kind, String> MODEL_IDS = Map.of(
        Kind.OFFER, "OpenQuestsDialogues_QuestMarker_Offer",
        Kind.TURN_IN, "OpenQuestsDialogues_QuestMarker_TurnIn");

    private final ComponentType<EntityStore, OpenQuestsDialoguesOverheadMarker> markerType;
    private final ResourceType<EntityStore, OpenQuestsDialoguesMarkerPairs> pairsType;

    OpenQuestsDialoguesMarkerEntities(ComponentType<EntityStore, OpenQuestsDialoguesOverheadMarker> markerType,
                                      ResourceType<EntityStore, OpenQuestsDialoguesMarkerPairs> pairsType) {
        this.markerType = markerType;
        this.pairsType = pairsType;
    }

    /** Moves markers before the tracker samples their positions. */
    @Override
    @Nonnull
    public Set<Dependency<EntityStore>> getDependencies() {
        return Set.of(new SystemDependency<>(Order.BEFORE, EntityTrackerSystems.RefreshVisibilityGrid.class));
    }

    /** Follows loaded NPCs every tick and removes models whose NPC has gone. */
    @Override
    public void tick(float dt, int systemIndex, @Nonnull Store<EntityStore> store) {
        var pairs = store.getResource(pairsType).npcs;
        var iterator = pairs.entrySet().iterator();
        while (iterator.hasNext()) {
            var pair = iterator.next();
            Vector3d position = anchor(store, pair.getKey());
            if (position == null) {
                remove(store, pair.getValue());
                iterator.remove();
                continue;
            }
            for (var marker : pair.getValue().values()) {
                if (marker.isValid()) {
                    store.getComponent(marker, TransformComponent.getComponentType()).setPosition(position);
                }
            }
        }
    }

    void reconcile(Store<EntityStore> store, Set<UUID> required) {
        var pairs = store.getResource(pairsType).npcs;
        pairs.entrySet().removeIf(pair -> {
            if (required.contains(pair.getKey())) return false;
            remove(store, pair.getValue());
            return true;
        });
        for (UUID npc : required) {
            Vector3d position = anchor(store, npc);
            if (position == null) continue;
            var pair = pairs.computeIfAbsent(npc, ignored -> new EnumMap<>(Kind.class));
            MODEL_IDS.forEach((kind, modelId) -> {
                var existing = pair.get(kind);
                if (existing != null && existing.isValid()) return;
                var asset = ModelAsset.getAssetMap().getAsset(modelId);
                if (asset != null) pair.put(kind, spawn(store, npc, kind, Model.createUnitScaleModel(asset), position));
            });
        }
    }

    @Nullable
    private Vector3d anchor(Store<EntityStore> store, UUID npc) {
        var ref = store.getExternalData().getWorld().getEntityRef(npc);
        if (ref == null || !ref.isValid()) return null;
        var identity = store.getComponent(ref, OpenDialoguesPlugin.get().getIdentityType());
        var transform = store.getComponent(ref, TransformComponent.getComponentType());
        if (identity == null || identity.getCharacter() == null || transform == null) return null;
        var modelComponent = store.getComponent(ref, ModelComponent.getComponentType());
        double height = 1.0;
        if (modelComponent != null) {
            Model model = modelComponent.getModel();
            height = model.getEyeHeight(ref, store);
            if (height <= 0) {
                var bounds = model.getBoundingBox();
                height = bounds == null ? 1.0 : bounds.getMax().y;
            }
        }
        return new Vector3d(transform.getPosition()).add(0, height + 0.6, 0);
    }

    private Ref<EntityStore> spawn(Store<EntityStore> store, UUID npc, Kind kind, Model model, Vector3d position) {
        var holder = EntityStore.REGISTRY.newHolder();
        holder.addComponent(markerType, new OpenQuestsDialoguesOverheadMarker(npc, kind));
        holder.addComponent(TransformComponent.getComponentType(), new TransformComponent(position, Rotation3f.IDENTITY));
        holder.addComponent(ModelComponent.getComponentType(), new ModelComponent(model));
        holder.addComponent(NetworkId.getComponentType(), new NetworkId(store.getExternalData().takeNextNetworkId()));
        holder.ensureComponent(UUIDComponent.getComponentType());
        holder.ensureComponent(Intangible.getComponentType());
        holder.ensureComponent(EntityStore.REGISTRY.getNonSerializedComponentType());

        // The tracker seeds the loop for every viewer who starts seeing this model.
        var animation = new ActiveAnimationComponent();
        animation.setPlayingAnimation(AnimationSlot.Movement, "Idle");
        holder.addComponent(ActiveAnimationComponent.getComponentType(), animation);
        return store.addEntity(holder, AddReason.SPAWN);
    }

    private static void remove(Store<EntityStore> store, Map<Kind, Ref<EntityStore>> pair) {
        for (var marker : pair.values()) {
            if (marker.isValid()) store.removeEntity(marker, RemoveReason.REMOVE);
        }
    }

    static final class OpenQuestsDialoguesMarkerPairs implements Resource<EntityStore> {
        final Map<UUID, Map<Kind, Ref<EntityStore>>> npcs = new HashMap<>();

        /** Starts without entity references in a cloned world. */
        @Override
        public OpenQuestsDialoguesMarkerPairs clone() {
            return new OpenQuestsDialoguesMarkerPairs();
        }
    }
}
