package com.martelstudios.openquests.livingworldquests.run;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;

/** Keeps personal credit separate from participation in the wider run. */
public record PlayerAction(RunSnapshot run, PlayerActionKind action, @Nullable UUID player, Map<String, String> details) {
    /** Keeps the callback's details stable across subscribers. */
    public PlayerAction {
        details = Map.copyOf(details);
    }
}
