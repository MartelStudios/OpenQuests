package com.martelstudios.openquests.core.assignments.policy;

/**
 * How often one instant occasion hands a holder the quest. A lasting one, a period or an event,
 * is handed out at most once whatever this says.
 */
public enum PerOccasion {
    /**
     * Once per occasion key, ever: once for good on connection, once per world entered.
     */
    ONCE,

    /**
     * Every time the occasion happens.
     */
    EACH_TIME
}
