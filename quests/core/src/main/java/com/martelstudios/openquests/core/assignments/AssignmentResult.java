package com.martelstudios.openquests.core.assignments;

import javax.annotation.Nonnull;

/**
 * What one occasion did for the holders it reached, so a caller asking on demand knows whether
 * the item, the answer or the reward was spent.
 */
public enum AssignmentResult {
    /** At least one quest was handed out. */
    HANDED_OUT,
    /** The chance was rolled and missed: the occasion is spent all the same. */
    MISSED,
    /** Nothing could be handed out, so nothing was spent. */
    NOTHING_ELIGIBLE;

    /**
     * Several holders reached tell the caller what the luckiest of them got.
     */
    @Nonnull
    public AssignmentResult or(@Nonnull AssignmentResult other) {
        return other.ordinal() < ordinal() ? other : this;
    }
}
