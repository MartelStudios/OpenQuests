package com.martelstudios.openquests.core.assignments;

/**
 * Whether a quest handed out opens a line of its own or carries on the chain of the quest the
 * occasion follows.
 */
public enum Line {
    /**
     * Opens its own line, its origin this assignment, quest and occasion.
     */
    NEW,

    /**
     * Carries on the chain of the occasion's parent quest, taking its origin and giver.
     */
    CONTINUE
}
