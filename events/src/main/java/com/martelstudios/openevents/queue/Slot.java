package com.martelstudios.openevents.queue;

/**
 * The screen as a turn sees it. A turn often has to change thread before it draws, and may have lost
 * the screen on the way.
 */
public interface Slot {

    /**
     * Asked right before showing or hiding, from the thread that does it.
     *
     * @return {@code false} when the turn no longer has the screen, and must not touch it.
     */
    boolean claim();

    /**
     * Gives the screen to the next turn.
     */
    void release();

    /**
     * Puts the turn back at the head of the queue, for a player who cannot see anything yet.
     */
    void postpone();
}
