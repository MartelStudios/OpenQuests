package com.martelstudios.opennotifications.titles;

import com.hypixel.hytale.protocol.ToClientPacket;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Finds the sound of a held title. The packet names no title, but the server always sends it right
 * after, from the same call.
 */
final class TitleSoundPairing {

    private static final long WINDOW_MILLIS = 50;

    @Nullable
    private HeldTitle title;
    private Thread thread;
    private long heldAt;

    /**
     * Expects the sound of {@code title} next, or none when the last title was not held.
     */
    synchronized void expect(@Nullable HeldTitle title, long now) {
        this.title = title;
        this.thread = Thread.currentThread();
        this.heldAt = now;
    }

    /**
     * @return whether the sound was the expected one, and now waits with its title.
     */
    synchronized boolean claim(@Nonnull ToClientPacket sound, long now) {
        if (title == null || thread != Thread.currentThread()) return false;

        HeldTitle expecting = title;
        title = null;
        return now - heldAt <= WINDOW_MILLIS && expecting.attach(sound);
    }
}
