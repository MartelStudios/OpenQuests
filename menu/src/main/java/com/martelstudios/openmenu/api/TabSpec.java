package com.martelstudios.openmenu.api;

import com.martelstudios.openmenu.domain.MenuIds;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Objects;

/**
 * Stable tab metadata. Lower priorities appear first, with ties sorted by ID.
 * @param id lowercase namespace:key, excluding the personal shortcut namespace
 * @param translationKey localized title key
 * @param priority initial display order
 * @param permission required permission node, or null for public tabs
 * @param icon image of the menu tile, a path under {@code Common} such as {@code Icons/MyMod/Shop.png}, or null for the theme's mark
 */
public record TabSpec(@Nonnull String id, @Nonnull String translationKey, int priority, @Nullable String permission, @Nullable String icon) {
    /** Describes a tab without an image of its own. */
    public TabSpec(@Nonnull String id, @Nonnull String translationKey, int priority, @Nullable String permission) {
        this(id, translationKey, priority, permission, null);
    }

    /** Rejects invalid IDs, blank translation keys, permission nodes and icons. */
    public TabSpec {
        if (!MenuIds.isValid(id) || MenuIds.isShortcut(id)) {
            throw new IllegalArgumentException("Invalid or reserved tab ID: " + id);
        }
        if (Objects.requireNonNull(translationKey).isBlank()) throw new IllegalArgumentException("Blank title key");
        if (permission != null && permission.isBlank()) throw new IllegalArgumentException("Blank permission");
        if (icon != null && icon.isBlank()) throw new IllegalArgumentException("Blank icon");
    }
}
