package com.martelstudios.openquests.extension.quests.loot.npc;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The corpses about to drop their own loot in the current tick, to tell which one an item came from:
 * the game leaves no link between the two.
 */
final class NativeDropNotes {

    /**
     * Where the game drops an NPC's loot, above the feet of its corpse.
     */
    private static final double DROP_HEIGHT = 1;

    /**
     * @param corpse the live position, so a corpse pushed before its loot drops still matches
     */
    record Note(@Nonnull NPCComponent victim, @Nonnull Ref<EntityStore> killerRef, @Nonnull Vector3dc corpse) {}

    private final List<Note> notes = new ArrayList<>();
    private long tick;

    /**
     * Keeps the corpse for that tick only.
     */
    void add(long tick, @Nonnull Note note) {
        if (tick != this.tick) notes.clear();

        this.tick = tick;
        notes.add(note);
    }

    /**
     * Compares exactly, as the game computes the very same sum for every item of the corpse.
     *
     * @return the corpse that dropped an item appearing there, {@code null} when none did.
     */
    @Nullable
    Note find(long tick, @Nonnull Vector3dc item) {
        if (tick != this.tick) return null;

        for (Note note : notes) {
            if (new Vector3d(note.corpse()).add(0, DROP_HEIGHT, 0).equals(item)) return note;
        }

        return null;
    }
}
