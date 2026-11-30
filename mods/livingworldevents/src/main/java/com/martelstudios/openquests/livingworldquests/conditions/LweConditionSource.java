package com.martelstudios.openquests.livingworldquests.conditions;

import com.martelstudios.openquests.livingworldquests.lwe.LweSource;

import javax.annotation.Nullable;
import java.util.Optional;

/** Read access to LWE for dialogue conditions, installed once by the plugin. */
public final class LweConditionSource {

    // The bridge's only static of its own: OpenDialogues builds conditions through codecs, which cannot inject.
    @Nullable
    private static volatile LweSource installed;

    private LweConditionSource() {}

    /** Hands conditions the plugin's source before any dialogue is judged. */
    public static void install(LweSource source) {
        installed = source;
    }

    static Optional<LweSource> current() {
        return Optional.ofNullable(installed);
    }
}
