package com.martelstudios.openmenu.storage;

import com.martelstudios.openmenu.domain.MenuIds;

import javax.annotation.Nonnull;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * One immutable revision of a player's menu, including currently unavailable tabs.
 *
 * @param hidden the tabs and shortcuts left out of the menu, still listed by the organizer
 */
public record MenuPreferences(long revision, @Nonnull List<String> order, @Nonnull List<Shortcut> shortcuts, @Nonnull Set<String> hidden) {
    static final MenuPreferences EMPTY = new MenuPreferences(0, List.of(), List.of(), Set.of());

    /** Copies the collections and rejects ambiguous IDs. */
    public MenuPreferences {
        if (revision < 0) throw new IllegalArgumentException("Negative revision");
        order = List.copyOf(order);
        shortcuts = List.copyOf(shortcuts);
        // Absent from menus saved before tabs could be hidden
        hidden = hidden == null ? Set.of() : Set.copyOf(hidden);
        if (new HashSet<>(order).size() != order.size() || !order.stream().allMatch(MenuIds::isValid)) {
            throw new IllegalArgumentException("Invalid tab order");
        }
        if (shortcuts.stream().map(Shortcut::id).distinct().count() != shortcuts.size()) {
            throw new IllegalArgumentException("Duplicate shortcut ID");
        }
    }
}
