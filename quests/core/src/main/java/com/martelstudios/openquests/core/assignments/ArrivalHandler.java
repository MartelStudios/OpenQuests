package com.martelstudios.openquests.core.assignments;

import com.martelstudios.openquests.core.assignments.source.AssignmentSource;

import javax.annotation.Nonnull;
import java.util.function.Consumer;

/**
 * What one kind of source owes a player arriving, so a plugin source catches them up as the core's do.
 */
@FunctionalInterface
public interface ArrivalHandler<T extends AssignmentSource> {

    /**
     * Offers the occasions the source owes that arrival, none when it owes nothing.
     */
    void arrive(@Nonnull T source, @Nonnull Arrival arrival, @Nonnull Consumer<Occasion> offer);
}
