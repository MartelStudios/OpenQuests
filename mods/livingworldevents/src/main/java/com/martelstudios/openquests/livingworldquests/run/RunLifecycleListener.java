package com.martelstudios.openquests.livingworldquests.run;

/** Lets run features observe only the stages they need. */
public interface RunLifecycleListener {

    /** Offers work that can begin as soon as the run exists. */
    default void onStarted(RunSnapshot run) {}

    /** Reaches the player who entered the run after it began. */
    default void onJoined(RunJoin join) {}

    /** Reacts to a milestone as it changes during the run. */
    default void onStep(RunStepReached step) {}

    /** Settles features that depend on the outcome of a run. */
    default void onEnded(RunOutcome outcome) {}
}
