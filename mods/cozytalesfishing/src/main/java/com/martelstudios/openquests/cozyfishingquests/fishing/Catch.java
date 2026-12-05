package com.martelstudios.openquests.cozyfishingquests.fishing;

import java.util.UUID;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * A successful catch, as the bridge reads it from Cozy Tales: Fishing.
 *
 * @param itemId the item caught, null for a monster, which brings no item
 * @param newSpecies whether the fish enters the player's journal for the first time
 */
public record Catch(@Nonnull UUID player, @Nonnull CatchKind kind, @Nullable String itemId, boolean newSpecies) {}
