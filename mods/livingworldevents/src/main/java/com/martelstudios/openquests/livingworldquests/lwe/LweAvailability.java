package com.martelstudios.openquests.livingworldquests.lwe;

import dev.noeking.livingworld.api.LweApi;

/** Isolates the compatibility check so bridge codecs can load regardless of API linkage. */
public final class LweAvailability {

    private LweAvailability() {}

    /** Checks the runtime API version, which a direct constant reference would inline. */
    public static boolean ready() {
        try {
            return LweApi.class.getField("VERSION").getInt(null) == 1 && LweApi.ready();
        } catch (ReflectiveOperationException | LinkageError unavailable) {
            return false;
        }
    }
}
