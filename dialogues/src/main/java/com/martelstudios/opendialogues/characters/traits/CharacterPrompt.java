package com.martelstudios.opendialogues.characters.traits;

import com.hypixel.hytale.component.ComponentAccessor;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.modules.entity.component.Interactable;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import com.hypixel.hytale.server.npc.role.Role;
import com.hypixel.hytale.server.npc.role.support.StateSupport;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Keeps the F prompt on an NPC carrying a character, even when its role turns it off on every tick
 * as the game's neutral animals do.
 */
public final class CharacterPrompt {

    // The engine drops the prompt once no one is listed, and only an invalid reference outlives its cleanup
    static final Ref<EntityStore> HOLDER = new Ref<>(null);

    private CharacterPrompt() {}

    /**
     * Shows the prompt and keeps the role from removing it. Safe to repeat.
     */
    public static void hold(@Nonnull ComponentAccessor<EntityStore> accessor, @Nonnull Ref<EntityStore> npc) {
        StateSupport state = interactiveState(accessor, npc);
        if (state != null) state.setInteractable(HOLDER, true);
        accessor.ensureAndGetComponent(npc, Interactable.getComponentType());
    }

    /**
     * Removes the prompt and hands it back to the role.
     */
    public static void release(@Nonnull ComponentAccessor<EntityStore> accessor, @Nonnull Ref<EntityStore> npc) {
        StateSupport state = interactiveState(accessor, npc);
        if (state != null) state.setInteractable(HOLDER, false);
        accessor.tryRemoveComponent(npc, Interactable.getComponentType());
    }

    /**
     * @return {@code null} for a role without an interaction, which lists no one and never touches the prompt.
     */
    @Nullable
    private static StateSupport interactiveState(@Nonnull ComponentAccessor<EntityStore> accessor, @Nonnull Ref<EntityStore> npc) {
        NPCComponent entity = accessor.getComponent(npc, NPCComponent.getComponentType());
        Role role = entity == null ? null : entity.getRole();
        return role == null || role.getInteractionInstruction() == null ? null : StateSupport.get(npc, accessor);
    }
}
