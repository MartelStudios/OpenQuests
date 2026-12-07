package com.martelstudios.openquests.extension.themes;

import javax.annotation.Nonnull;
import java.util.Map;

/**
 * A theme as a display draws it: its own documents over the display's, so a theme naming only a
 * few documents still yields a whole screen.
 *
 * @param id the theme this was resolved from
 * @param documents the theme's own documents, by key
 * @param fallback the display's documents, which also define the keys there are
 */
public record Theme(@Nonnull String id, @Nonnull Map<String, String> documents, @Nonnull Map<String, String> fallback) {

    /**
     * @return the path of the document drawn for that key, the theme's own if it has one.
     * @throws IllegalArgumentException for a key the display does not define, which is a code error.
     */
    @Nonnull
    public String document(@Nonnull String key) {
        String own = documents.get(key);
        if (own != null) return own;

        String fallen = fallback.get(key);
        if (fallen == null) throw new IllegalArgumentException("No theme document named " + key);
        return fallen;
    }
}
