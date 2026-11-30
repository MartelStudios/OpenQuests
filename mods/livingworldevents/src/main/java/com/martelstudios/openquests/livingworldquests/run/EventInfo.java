package com.martelstudios.openquests.livingworldquests.run;

import java.util.List;

/** Provides event names and valid result IDs for authors. */
public record EventInfo(String id, String name, String category, boolean enabled, List<String> results) {
    /** Retains a stable result catalog even if the source is reconfigured. */
    public EventInfo {
        results = List.copyOf(results);
    }
}
