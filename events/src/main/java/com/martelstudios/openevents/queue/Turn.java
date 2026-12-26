package com.martelstudios.openevents.queue;

import javax.annotation.Nonnull;

/**
 * What happens when an announcement gets the screen.
 */
public interface Turn {

    /**
     * @return how long the screen is taken, in milliseconds.
     */
    long durationMillis();

    /**
     * Takes the screen.
     *
     * @param failed gives the screen back at once, for a turn that could not be shown
     */
    void start(@Nonnull Runnable failed);

    /**
     * Leaves the screen before the end of the turn. May run before {@link #start} when another thread cancels.
     */
    void stop();
}
