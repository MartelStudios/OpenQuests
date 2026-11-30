package com.martelstudios.openquests.livingworldquests.assignments;

import com.martelstudios.openquests.core.assignments.Occasion;
import com.martelstudios.openquests.core.models.QuestOrigin;
import com.martelstudios.openquests.livingworldquests.run.RunIdentity;

import javax.annotation.Nullable;
import java.util.Optional;

/** Keeps run identity in the existing assignment origin, including after a restart. */
public final class RunOccasion {

    private static final String PREFIX = "lwe:";

    private RunOccasion() {}

    /** Supplies a key that stays unique when two worlds issue the same token. */
    public static String keyOf(RunIdentity run) {
        return PREFIX + run.token() + ":" + run.world();
    }

    /** Recovers the whole identity while ignoring origins owned by other triggers. */
    public static Optional<RunIdentity> runOf(@Nullable QuestOrigin origin) {
        String key = Occasion.pushedKey(origin == null ? null : origin.getOccasion()).orElse(null);
        if (key == null || !key.startsWith(PREFIX)) return Optional.empty();

        int worldDelimiter = key.indexOf(':', PREFIX.length());
        if (worldDelimiter < 0 || worldDelimiter == key.length() - 1) return Optional.empty();

        try {
            long token = Long.parseLong(key, PREFIX.length(), worldDelimiter, 10);
            return Optional.of(new RunIdentity(key.substring(worldDelimiter + 1), token));
        } catch (NumberFormatException malformed) {
            return Optional.empty();
        }
    }
}
