package com.martelstudios.openmenu.api;

/** Ownership of a tab. Close it when the contributing plugin stops. */
@FunctionalInterface
public interface Registration extends AutoCloseable {
    /** Removes only this registration. Repeated calls have no effect. */
    @Override
    void close();
}
