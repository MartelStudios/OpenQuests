package com.martelstudios.openquests.extension.quests.stat;

import com.hypixel.hytale.protocol.EntityStatInitUpdate;
import com.hypixel.hytale.protocol.EntityStatPutModifierUpdate;
import com.hypixel.hytale.protocol.EntityStatRemoveModifierUpdate;
import com.hypixel.hytale.protocol.EntityStatResetUpdate;
import com.hypixel.hytale.protocol.EntityStatUpdate;
import it.unimi.dsi.fastutil.floats.FloatList;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * What a stat lost during one tick, read from the change log an {@code EntityStatMap} keeps until
 * {@code EntityStatsSystems.ClearChanges} empties it. The log rather than the value: regeneration
 * landing in the same tick as a cost would otherwise hide part of it.
 */
public final class StatLoss {

    /** Floats logged per change: the value before, the value after, the stat's minimum. */
    private static final int STRIDE = 3;

    private StatLoss() {}

    /**
     * Adds up the falls of one stat's logged changes. A respawn reset and a maximum moving are not
     * the player losing anything, so those changes are left out.
     *
     * @param updates the stat's changes this tick, {@code null} when it did not change.
     * @param values  what was logged with each change, {@value #STRIDE} floats per entry.
     * @return the points lost, never negative.
     */
    public static double measure(@Nullable List<EntityStatUpdate> updates, @Nullable FloatList values) {
        if (updates == null || values == null) return 0;

        double lost = 0;
        for (int i = 0; i < updates.size() && i * STRIDE + 1 < values.size(); i++) {
            if (!counts(updates.get(i))) continue;

            float before = values.getFloat(i * STRIDE);
            float after = values.getFloat(i * STRIDE + 1);
            if (after < before) lost += before - after;
        }
        return lost;
    }

    private static boolean counts(@Nonnull EntityStatUpdate update) {
        return !(update instanceof EntityStatResetUpdate || update instanceof EntityStatInitUpdate
            || update instanceof EntityStatPutModifierUpdate || update instanceof EntityStatRemoveModifierUpdate);
    }
}
