package com.martelstudios.opennotifications.api;

import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.opennotifications.queue.AnnouncementQueue;
import com.martelstudios.opennotifications.queue.Turn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Where mods submit what they show in the middle of a player's screen, so that it waits for its turn.
 */
public final class OpenNotifications {

    /** Lets a mod cancel an announcement from the same call that made it, before anyone sees it. */
    private static final long START_DELAY_MILLIS = 50;

    private static final AnnouncementHandle OVER = new AnnouncementHandle() {
        @Override
        public void cancel() {}

        @Override
        public boolean isDone() {
            return true;
        }
    };

    private static volatile OpenNotifications instance;

    private final Function<UUID, PlayerRef> players;
    private final Function<UUID, AnnouncementQueue> queues;
    private final BiFunction<Announcement, PlayerRef, Turn> turns;

    /**
     * Built by the plugin at setup; mods use {@link #get()}.
     *
     * @param players finds an online player, {@code null} for one who is not
     */
    public OpenNotifications(@Nonnull Function<UUID, PlayerRef> players, @Nonnull Function<UUID, AnnouncementQueue> queues, @Nonnull BiFunction<Announcement, PlayerRef, Turn> turns) {
        this.players = players;
        this.queues = queues;
        this.turns = turns;
    }

    /**
     * @return the running service.
     * @throws IllegalStateException before OpenNotifications set up, which a mod depending on it never sees.
     */
    @Nonnull
    public static OpenNotifications get() {
        OpenNotifications events = instance;
        if (events == null) throw new IllegalStateException("OpenNotifications is not set up");
        return events;
    }

    /**
     * Makes {@code events} the one {@link #get()} returns. Called by the plugin.
     */
    public static void install(@Nullable OpenNotifications events) {
        instance = events;
    }

    /**
     * Queues an announcement for a player. It is given up after waiting 15 seconds, and never shown
     * to a player who is offline.
     *
     * @return the handle to cancel it with.
     * @throws IllegalArgumentException if its duration is out of bounds.
     */
    @Nonnull
    public AnnouncementHandle announce(@Nonnull UUID player, @Nonnull Announcement announcement) {
        PlayerRef playerRef = players.apply(player);
        if (playerRef == null) return OVER;

        return queues.apply(player).submit(turns.apply(announcement, playerRef), START_DELAY_MILLIS);
    }
}
