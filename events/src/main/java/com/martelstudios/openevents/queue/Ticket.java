package com.martelstudios.openevents.queue;

import com.martelstudios.openevents.api.AnnouncementHandle;

/**
 * A place in the queue.
 */
public interface Ticket extends AnnouncementHandle {

    /**
     * @return whether the announcement has not reached the screen yet and still may.
     */
    boolean isWaiting();

    /**
     * Shortens the turn on screen so that it ends after {@code delayMillis}. Does nothing in any other state.
     */
    void endAfter(long delayMillis);
}
