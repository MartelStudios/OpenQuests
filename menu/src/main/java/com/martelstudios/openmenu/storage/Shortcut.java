package com.martelstudios.openmenu.storage;

import com.martelstudios.openmenu.domain.MenuIds;

import javax.annotation.Nonnull;

/** A private shortcut whose command still requires authorization at activation. */
public record Shortcut(@Nonnull String id, @Nonnull String title, @Nonnull String command) {
    /** Rejects foreign IDs, empty labels and multiline input. */
    public Shortcut {
        if (!MenuIds.isValid(id) || !MenuIds.isShortcut(id)) throw new IllegalArgumentException("Invalid shortcut ID");
        if (title.isBlank() || title.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Invalid shortcut title");
        }
        if (command.isBlank() || command.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Invalid shortcut command");
        }
    }

    /** Assigns a stable ID independent of the display title and command. */
    @Nonnull
    public static Shortcut create(@Nonnull String title, @Nonnull String command) {
        return new Shortcut(MenuIds.newShortcut(), title, command);
    }
}
