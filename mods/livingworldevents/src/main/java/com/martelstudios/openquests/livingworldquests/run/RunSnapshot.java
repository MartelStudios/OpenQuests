package com.martelstudios.openquests.livingworldquests.run;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Freezes the state listeners are allowed to use after the LWE callback. */
public record RunSnapshot(String world, String eventId, String eventName, long token, String phase, double secondsIn,
                          @Nullable double[] position, List<UUID> participants, Map<StepKey, String> steps,
                          @Nullable String result) {
    /** Distinguishes generic milestones from the same milestone for a named boss. */
    public record StepKey(RunStep step, @Nullable String bossId) {}

    /** Takes ownership of mutable callback data before it can change. */
    public RunSnapshot {
        position = position == null ? null : position.clone();
        participants = List.copyOf(participants);
        steps = Map.copyOf(steps);
    }

    /** Keeps readers from changing the location seen by other subscribers. */
    @Override
    @Nullable
    public double[] position() {
        return position == null ? null : position.clone();
    }

    /** Distinguishes this run from other worlds' runs with the same token. */
    public RunIdentity identity() {
        return new RunIdentity(world, token);
    }
}
