package com.martelstudios.openquests.cozyfishingquests.fishing;

import java.util.UUID;
import javax.annotation.Nonnull;

/**
 * A fish or a decoration a player put into an aquarium.
 *
 * @param decoration whether the item is a decoration rather than a fish
 */
public record AquariumStocking(@Nonnull UUID player, @Nonnull String itemId, boolean decoration) {}
