package com.martelstudios.openquests.core.assignments.policy;

/**
 * What an occasion does while what an earlier hand-out opened still runs for the holder.
 */
public enum WhileRunning {
    /**
     * Hands out anyway, the old line running on beside the new one.
     */
    STACK,

    /**
     * Skips the occasion until the line ends, however it ends.
     */
    WAIT,

    /**
     * Fails the running line and hands out anew.
     */
    REPLACE
}
