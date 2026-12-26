package com.martelstudios.opennotifications;

import com.martelstudios.opennotifications.queue.AnnouncementQueue;
import com.martelstudios.opennotifications.queue.Scheduler;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The queue of every online player.
 */
final class PlayerQueues {

    private final Map<UUID, AnnouncementQueue> queues = new ConcurrentHashMap<>();
    private final Scheduler scheduler;

    PlayerQueues(@Nonnull Scheduler scheduler) {
        this.scheduler = scheduler;
    }

    /**
     * @return the player's queue, a new one the first time.
     */
    @Nonnull
    AnnouncementQueue of(@Nonnull UUID player) {
        return queues.computeIfAbsent(player, id -> new AnnouncementQueue(scheduler));
    }

    /**
     * Drops every queue, whose announcements are then over.
     */
    void clear() {
        queues.values().forEach(AnnouncementQueue::clear);
        queues.clear();
    }

    /**
     * Drops the queue of a player who left.
     */
    void forget(@Nonnull UUID player) {
        AnnouncementQueue queue = queues.remove(player);
        if (queue != null) queue.clear();
    }
}
