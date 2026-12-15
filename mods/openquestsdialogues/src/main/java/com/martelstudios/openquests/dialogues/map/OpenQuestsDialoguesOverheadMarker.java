package com.martelstudios.openquests.dialogues.map;

import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.openquests.dialogues.map.OverheadMarkerKinds.Kind;

import java.util.UUID;

/** Identifies the NPC and quest state represented by a transient model entity. */
record OpenQuestsDialoguesOverheadMarker(UUID npc, Kind kind) implements Component<EntityStore> {

    /** Shares the immutable marker tag. */
    @Override
    public OpenQuestsDialoguesOverheadMarker clone() {
        return this;
    }
}
