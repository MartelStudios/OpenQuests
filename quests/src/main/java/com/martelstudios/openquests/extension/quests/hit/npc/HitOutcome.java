package com.martelstudios.openquests.extension.quests.hit.npc;

import com.hypixel.hytale.server.core.modules.entity.damage.Damage;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * How a hit on an NPC ended, as a hit quest filters it.
 */
public enum HitOutcome {
    /** The hit dealt damage and was not blocked. */
    LANDED,
    /** The victim guarded against the hit, whatever damage got through. */
    BLOCKED;

    /**
     * @return the hit's outcome, {@code null} for a hit neither blocked nor damaging, or for an
     * effect ticking on the victim.
     */
    @Nullable
    public static HitOutcome of(@Nonnull Damage damage) {
        // An effect's damage names the player who applied it, yet each tick is no blow of theirs
        if (damage.getSource() instanceof Damage.EntityEffectSource) return null;
        if (Boolean.TRUE.equals(damage.getIfPresentMetaObject(Damage.BLOCKED))) return BLOCKED;
        return damage.getAmount() > 0 ? LANDED : null;
    }
}
