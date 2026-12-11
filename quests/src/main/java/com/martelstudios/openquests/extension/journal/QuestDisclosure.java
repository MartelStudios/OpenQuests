package com.martelstudios.openquests.extension.journal;

/**
 * How much of a quest one player may know.
 */
public enum QuestDisclosure {
    /** Nothing, not even that it exists. */
    ABSENT,

    /** That it exists, as a question mark. */
    MASKED,

    /** Everything. */
    REVEALED
}
