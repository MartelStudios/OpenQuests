package com.martelstudios.opennotifications;

import javax.annotation.Nonnull;

/**
 * Marks what the current thread sends during a turn, so that it is not queued a second time.
 */
public final class OwnPackets {

    private final ThreadLocal<Boolean> sending = ThreadLocal.withInitial(() -> false);

    /**
     * Runs {@code action}, everything it sends from this thread being part of a turn.
     */
    public void send(@Nonnull Runnable action) {
        boolean outer = sending.get();
        sending.set(true);
        try {
            action.run();
        } finally {
            sending.set(outer);
        }
    }

    /**
     * @return whether this thread is sending what belongs to a turn.
     */
    public boolean isSending() {
        return sending.get();
    }
}
