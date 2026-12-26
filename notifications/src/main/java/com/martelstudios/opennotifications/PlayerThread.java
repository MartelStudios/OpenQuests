package com.martelstudios.opennotifications;

import com.hypixel.hytale.server.core.universe.PlayerRef;

import javax.annotation.Nonnull;

/**
 * Reaches players on the thread their world runs on.
 */
@FunctionalInterface
public interface PlayerThread {

    /**
     * Runs {@code task} on the thread of the player's world.
     *
     * @param absent run instead for a player who is in no world
     */
    void run(@Nonnull PlayerRef player, @Nonnull Runnable task, @Nonnull Runnable absent);
}
