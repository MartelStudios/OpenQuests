package com.martelstudios.opennotifications.titles;

import com.hypixel.hytale.protocol.ToClientPacket;
import com.martelstudios.opennotifications.queue.Slot;
import com.martelstudios.opennotifications.queue.Turn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.function.Consumer;

/**
 * The turn of a native title taken off the wire, sent again as it was.
 */
final class HeldTitle implements Turn {

    private final ToClientPacket title;
    private final long durationMillis;
    private final Consumer<ToClientPacket> sender;
    @Nullable
    private ToClientPacket sound;
    private boolean started;

    HeldTitle(@Nonnull ToClientPacket title, long durationMillis, @Nonnull Consumer<ToClientPacket> sender) {
        this.title = title;
        this.durationMillis = durationMillis;
        this.sender = sender;
    }

    /**
     * Makes a sound play with the title.
     *
     * @return {@code false} when the title is already on screen, the sound then being due now.
     */
    synchronized boolean attach(@Nonnull ToClientPacket sound) {
        if (started) return false;
        this.sound = sound;
        return true;
    }

    @Override
    public long durationMillis() {
        return durationMillis;
    }

    @Override
    public void start(@Nonnull Slot slot) {
        if (!slot.claim()) return;

        ToClientPacket with;
        synchronized (this) {
            started = true;
            with = sound;
        }
        sender.accept(title);
        if (with != null) sender.accept(with);
    }

    /** Only its sender hides a native title, and that packet reaches the client on its own. */
    @Override
    public void stop(@Nonnull Slot slot) {
        slot.release();
    }
}
