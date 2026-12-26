package com.martelstudios.opennotifications.queue;

import com.martelstudios.opennotifications.api.AnnouncementHandle;

/**
 * A place in the queue.
 */
public interface Ticket extends AnnouncementHandle {

    /**
     * Cancels the announcement only if it has not reached the screen.
     *
     * @return whether it was cancelled.
     */
    boolean cancelIfWaiting();

    /**
     * Shortens the turn on screen so that it ends after {@code delayMillis}. Does nothing in any other state.
     */
    void endAfter(long delayMillis);
}
