package com.martelstudios.opennotifications.queue;

import javax.annotation.Nonnull;

/**
 * Tells the time and runs tasks later.
 */
public interface Scheduler {

    /**
     * @return a time in milliseconds that never goes back.
     */
    long now();

    /**
     * Runs {@code task} once {@code delayMillis} have passed.
     */
    void schedule(@Nonnull Runnable task, long delayMillis);
}
