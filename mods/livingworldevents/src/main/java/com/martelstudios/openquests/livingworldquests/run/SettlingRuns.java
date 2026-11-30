package com.martelstudios.openquests.livingworldquests.run;

/** Tells which ended runs are still settling their final credit. */
@FunctionalInterface
public interface SettlingRuns {

    /** A run settling has left LWE's live list but must not count as vanished yet. */
    boolean isSettling(RunIdentity run);
}
