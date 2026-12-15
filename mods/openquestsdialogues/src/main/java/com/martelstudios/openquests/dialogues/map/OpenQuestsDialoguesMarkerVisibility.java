package com.martelstudios.openquests.dialogues.map;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.ResourceType;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.server.core.modules.entity.tracker.EntityVisibilityFilter;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.openquests.dialogues.map.OpenQuestsDialoguesOverheadMarkers.OpenQuestsDialoguesMarkerCache;

import javax.annotation.Nonnull;

/** Limits each overhead model to viewers whose cached decision matches it. */
final class OpenQuestsDialoguesMarkerVisibility extends EntityVisibilityFilter {
    private final ComponentType<EntityStore, OpenQuestsDialoguesOverheadMarker> markerType;
    private final ResourceType<EntityStore, OpenQuestsDialoguesMarkerCache> cacheType;

    OpenQuestsDialoguesMarkerVisibility(ComponentType<EntityStore, OpenQuestsDialoguesOverheadMarker> markerType,
                                        ResourceType<EntityStore, OpenQuestsDialoguesMarkerCache> cacheType) {
        this.markerType = markerType;
        this.cacheType = cacheType;
    }

    /** Selects only overhead marker models. */
    @Nonnull
    @Override
    public Query<EntityStore> getQuery() {
        return markerType;
    }

    /** All viewers need filtering because a viewer without a decision sees no marker. */
    @Override
    public boolean appliesTo(@Nonnull ArchetypeChunk<EntityStore> viewerChunk, int viewerIndex,
                             @Nonnull CommandBuffer<EntityStore> commands) {
        return true;
    }

    /** Hides the model unless this viewer's cached kind matches. */
    @Override
    public boolean isHidden(@Nonnull ArchetypeChunk<EntityStore> viewerChunk, int viewerIndex,
                            @Nonnull Ref<EntityStore> targetRef, @Nonnull CommandBuffer<EntityStore> commands) {
        var player = viewerChunk.getComponent(viewerIndex, PlayerRef.getComponentType());
        if (player == null) return true;
        var kinds = commands.getResource(cacheType).players.get(player.getUuid());
        if (kinds == null) return true;
        var marker = commands.getComponent(targetRef, markerType);
        return marker == null || kinds.get(marker.npc()) != marker.kind();
    }
}
