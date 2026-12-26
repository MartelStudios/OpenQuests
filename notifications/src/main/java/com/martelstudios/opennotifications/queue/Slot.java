package com.martelstudios.opennotifications.queue;

/**
 * The screen as a turn sees it. A turn often has to change thread before it draws, and may have lost
 * the screen on the way.
 */
public interface Slot {

    /**
     * Asked right before showing, from the thread that does it.
     *
     * @return {@code false} when the turn no longer has the screen or was already shown, and must not draw.
     */
    boolean claim();

    /**
     * Asked right before hiding, from the thread that does it. The screen is then kept until {@link #release}.
     *
     * @return {@code false} when there is nothing of this turn left to wipe.
     */
    boolean claimToWipe();

    /**
     * Gives the screen to the next turn.
     */
    void release();

    /**
     * Puts the turn back at the head of the queue, for a player who cannot see anything yet.
     */
    void postpone();
}
