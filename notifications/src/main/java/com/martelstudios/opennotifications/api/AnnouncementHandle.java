package com.martelstudios.opennotifications.api;

/**
 * An announcement submitted to a player's queue, held by the mod that submitted it.
 */
public interface AnnouncementHandle {

    /**
     * Takes the announcement back. Still waiting, it is never shown; on screen, it is hidden and the
     * next one starts; over already, nothing happens.
     */
    void cancel();

    /**
     * @return whether the announcement is over: shown to the end, given up after waiting too long, or cancelled.
     */
    boolean isDone();
}
