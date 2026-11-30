package com.martelstudios.openquests.livingworldquests.run;

/** Hears that an ended run is closed: its final credit is settled. */
@FunctionalInterface
public interface RunCloseListener {

    /** Runs after every final objective credit of that run, so it may fail what stayed incomplete. */
    void onClosed(RunOutcome outcome);
}
