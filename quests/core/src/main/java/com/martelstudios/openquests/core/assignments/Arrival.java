package com.martelstudios.openquests.core.assignments;

import com.hypixel.hytale.server.core.universe.world.World;
import com.martelstudios.openquests.core.utils.EntityComponents;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.UUID;

/**
 * A player arriving, once the core restored their records: each source decides what it owes them,
 * a connection, a world entered, a period that began while they were away.
 *
 * @param playerId the arriving player
 * @param player the player's components, through which they are reached before being online
 * @param world the world entered, {@code null} on connection
 * @param kind how the player arrives
 */
public record Arrival(@Nonnull UUID playerId, @Nonnull EntityComponents player, @Nullable World world, @Nonnull Kind kind) {

    /** How the player arrives. */
    public enum Kind {
        CONNECT,
        ENTER_WORLD
    }
}
