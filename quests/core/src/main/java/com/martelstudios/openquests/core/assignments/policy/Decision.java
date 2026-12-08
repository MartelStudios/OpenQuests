package com.martelstudios.openquests.core.assignments.policy;

/**
 * What an occasion comes to for one holder.
 */
public enum Decision {
    /**
     * Nothing is handed out.
     */
    SKIP,

    /**
     * A new quest is handed out.
     */
    HAND_OUT,

    /**
     * A new quest is handed out, and what the earlier one opened, still running, fails.
     */
    REPLACE
}
