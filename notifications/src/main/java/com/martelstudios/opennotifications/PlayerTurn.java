package com.martelstudios.opennotifications;

import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.opennotifications.api.Announcement;
import com.martelstudios.opennotifications.queue.Slot;
import com.martelstudios.opennotifications.queue.Turn;

import javax.annotation.Nonnull;
import java.util.function.Consumer;

/**
 * The turn of an announcement submitted by a mod.
 */
final class PlayerTurn implements Turn {

    private final Announcement announcement;
    private final PlayerRef player;
    private final PlayerThread thread;
    private final OwnPackets ownPackets;
    private final Consumer<Throwable> errors;
    private final long durationMillis;

    /**
     * @param errors told what the announcement throws
     * @throws IllegalArgumentException if the duration of the announcement is out of bounds.
     */
    PlayerTurn(@Nonnull Announcement announcement, @Nonnull PlayerRef player, @Nonnull PlayerThread thread, @Nonnull OwnPackets ownPackets, @Nonnull Consumer<Throwable> errors) {
        this.announcement = announcement;
        this.player = player;
        this.thread = thread;
        this.ownPackets = ownPackets;
        this.errors = errors;
        this.durationMillis = announcement.durationMillis();

        if (durationMillis < 1 || durationMillis > Announcement.MAX_DURATION_MILLIS) {
            throw new IllegalArgumentException("An announcement lasts from 1 to " + Announcement.MAX_DURATION_MILLIS + " ms, not " + durationMillis);
        }
    }

    @Override
    public long durationMillis() {
        return durationMillis;
    }

    @Override
    public void start(@Nonnull Slot slot) {
        thread.run(player, () -> {
            if (slot.claim() && !call(() -> announcement.show(player))) slot.release();
        }, slot::postpone);
    }

    @Override
    public void stop(@Nonnull Slot slot) {
        thread.run(player, () -> {
            if (!slot.claimToWipe()) return;
            try {
                call(() -> announcement.hide(player));
            } finally {
                slot.release();
            }
        }, slot::postponeWipe);
    }

    /** One mod's error must not reach the queue the others share. */
    private boolean call(@Nonnull Runnable action) {
        try {
            ownPackets.send(action);
            return true;
        } catch (Exception | LinkageError e) {
            errors.accept(e);
            return false;
        }
    }
}
