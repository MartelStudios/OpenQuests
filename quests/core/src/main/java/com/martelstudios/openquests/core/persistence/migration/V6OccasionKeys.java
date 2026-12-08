package com.martelstudios.openquests.core.persistence.migration;

import javax.annotation.Nonnull;
import java.util.Optional;
import java.util.function.Function;

/**
 * Maps v5 saved occasion keys to v6 ones, shared by every storage so they rewrite alike.
 * Removed in v7 together with the v6 migration.
 */
public final class V6OccasionKeys {

    private final Function<String, Optional<String>> sourceTypeOf;

    /** Takes the v6 source type of an assignment id, read from the loaded assets. */
    public V6OccasionKeys(@Nonnull Function<String, Optional<String>> sourceTypeOf) {
        this.sourceTypeOf = sourceTypeOf;
    }

    /** Returns the v6 key for a saved one, or the same value when nothing compares it any more. */
    @Nonnull
    public String rewrite(@Nonnull String assignmentId, @Nonnull String occasion) {
        if (occasion.startsWith("world:")) {
            return "enter@" + occasion;
        }
        if (!occasion.equals("once")) {
            return occasion;
        }
        return switch (sourceTypeOf.apply(assignmentId).orElse("")) {
            case "Connect" -> "connect";
            case "EnterWorld" -> "enter";
            default -> occasion;
        };
    }
}
