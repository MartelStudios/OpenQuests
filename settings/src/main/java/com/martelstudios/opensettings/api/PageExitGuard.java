package com.martelstudios.opensettings.api;

/** A page that can veto a navigation request from an external launcher. */
@FunctionalInterface
public interface PageExitGuard {
    /** Returns whether the current page can be replaced without losing changes. */
    boolean mayLeave();
}
