package com.martelstudios.openmenu.domain;

import javax.annotation.Nonnull;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * The ids of a menu's entries: {@code namespace:key}, one namespace being kept for personal shortcuts.
 */
public final class MenuIds {

    private static final String SHORTCUTS = "shortcut:";
    private static final Pattern ID = Pattern.compile("[a-z0-9][a-z0-9_.-]*:[a-z0-9][a-z0-9_.-]*");

    private MenuIds() {}

    /**
     * @return whether {@code id} is lowercase {@code namespace:key}.
     */
    public static boolean isValid(@Nonnull String id) {
        return ID.matcher(id).matches();
    }

    /**
     * @return whether {@code id} names a personal shortcut rather than a mod's tab.
     */
    public static boolean isShortcut(@Nonnull String id) {
        return id.startsWith(SHORTCUTS);
    }

    /**
     * @return an id no shortcut has yet.
     */
    @Nonnull
    public static String newShortcut() {
        return SHORTCUTS + UUID.randomUUID();
    }
}
