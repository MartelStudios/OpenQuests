package com.martelstudios.openquests.cozyfishingquests.fishing;

import javax.annotation.Nonnull;

/** Hears what players do with Cozy Tales: Fishing; each method does nothing unless overridden. */
public interface FishingListener {

    /** Called for every successful catch. */
    default void onCatch(@Nonnull Catch moment) {}

    /** Called once an aquarium accepted an item. */
    default void onAquariumStocked(@Nonnull AquariumStocking moment) {}
}
