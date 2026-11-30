package com.martelstudios.openquests.livingworldquests.spec;

import javax.annotation.Nullable;

/** Gives optional string filters the same wildcard as other OpenQuests integrations. */
public final class AnyValue {

    public static final String ALL = "ALL";

    private AnyValue() {}

    /** Treats an omitted filter and the editor's explicit wildcard alike. */
    public static boolean isAny(@Nullable String filter) {
        return filter == null || ALL.equalsIgnoreCase(filter);
    }

    /** Applies the wildcard before comparing authored and runtime IDs. */
    public static boolean matches(@Nullable String filter, @Nullable String actual) {
        return isAny(filter) || filter.equalsIgnoreCase(actual);
    }
}
