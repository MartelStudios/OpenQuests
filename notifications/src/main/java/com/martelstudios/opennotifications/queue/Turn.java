package com.martelstudios.opennotifications.queue;

import javax.annotation.Nonnull;

/**
 * What happens when an announcement gets the screen.
 */
public interface Turn {

    /**
     * @return how long the screen is taken, in milliseconds, counted from the moment it is claimed.
     */
    long durationMillis();

    /**
     * Claims the screen and draws, now or from another thread.
     */
    void start(@Nonnull Slot slot);

    /**
     * Claims the screen, wipes it and releases it, before the end of the turn. The next turn waits for the release.
     */
    void stop(@Nonnull Slot slot);
}
