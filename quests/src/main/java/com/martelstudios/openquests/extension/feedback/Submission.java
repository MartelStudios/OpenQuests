package com.martelstudios.openquests.extension.feedback;

/**
 * An outcome handed to an {@link OutcomeStage}.
 */
public interface Submission {

    /** An outcome there is nothing left to do about. */
    Submission OVER = new Submission() {
        @Override
        public void withdraw() {}

        @Override
        public boolean isDone() {
            return true;
        }
    };

    /**
     * Takes the outcome back, off the screen if it is there. Does nothing once it is over.
     */
    void withdraw();

    /**
     * @return whether the outcome can no longer be seen nor withdrawn.
     */
    boolean isDone();
}
