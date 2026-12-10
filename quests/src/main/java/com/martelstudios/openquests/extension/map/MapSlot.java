package com.martelstudios.openquests.extension.map;

import javax.annotation.Nonnull;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which players see someone else's content in the one slot the map gives to mods. Any thread.
 */
final class MapSlot {

    private final Set<UUID> taken = ConcurrentHashMap.newKeySet();

    /**
     * Follows what the game or another mod sends to the slot.
     *
     * @param clears  whether it empties the slot first.
     * @param content whether it puts something there.
     * @return whether the slot is now empty, our own content included.
     */
    boolean foreign(@Nonnull UUID player, boolean clears, boolean content) {
        if (content) {
            taken.add(player);
            return false;
        }
        if (!clears) return false;

        taken.remove(player);
        return true;
    }

    /**
     * @return whether our content would replace someone else's.
     */
    boolean isTaken(@Nonnull UUID player) {
        return taken.contains(player);
    }

    /**
     * Drops what is kept of a player who left.
     */
    void forget(@Nonnull UUID player) {
        taken.remove(player);
    }
}
