package com.martelstudios.openmenu.domain;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TabOrderTest {
    private final List<String> saved = List.of("settings", "hidden", "offline", "journal");
    private final Set<String> allowed = Set.of("journal", "settings");

    @Test
    void appendsOnlyNewIdsInDefaultOrder() {
        var defaults = List.of("journal", "quests", "settings", "quests", "shortcut:1");
        var merged = TabOrder.reconcile(saved, defaults);
        assertEquals(List.of("settings", "hidden", "offline", "journal", "quests", "shortcut:1"), merged);
        assertEquals(merged, TabOrder.reconcile(merged, defaults));
    }

    @Test
    void hiddenAndUninstalledTabsKeepTheirSlotsAcrossMovesAndReinstallation() {
        var moved = TabOrder.move(saved, allowed, "settings", 1);
        assertEquals(List.of("journal", "settings"), TabOrder.visible(moved, allowed));
        assertEquals(List.of("journal", "hidden", "offline", "settings"),
                TabOrder.reconcile(moved, List.of("offline", "journal", "settings")));
        assertEquals(saved, TabOrder.move(moved, allowed, "settings", -1));
    }

    @Test
    void ignoresStaleOrForbiddenMovesAndStopsAtEdges() {
        assertEquals(saved, TabOrder.move(saved, allowed, "hidden", 1));
        assertEquals(saved, TabOrder.move(saved, allowed, "missing", 1));
        assertEquals(saved, TabOrder.move(saved, allowed, "settings", -1));
        assertEquals(saved, TabOrder.move(saved, allowed, "journal", 1));
        assertThrows(IllegalArgumentException.class, () -> TabOrder.move(saved, allowed, "journal", -2));
    }
}
