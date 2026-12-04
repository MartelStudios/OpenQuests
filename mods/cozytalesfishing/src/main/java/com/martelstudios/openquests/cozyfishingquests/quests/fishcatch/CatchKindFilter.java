package com.martelstudios.openquests.cozyfishingquests.quests.fishcatch;

import com.martelstudios.openquests.cozyfishingquests.fishing.CatchKind;
import javax.annotation.Nonnull;

/** Which catches a catch quest counts, offered as a drop-down in the asset editor. */
public enum CatchKindFilter {
    All,
    Fish,
    Trash,
    Treasure,
    Monster;

    /** Whether a catch of the given kind counts. */
    public boolean accepts(@Nonnull CatchKind kind) {
        return this == All || name().equalsIgnoreCase(kind.name());
    }
}
