package com.martelstudios.openmenu.api;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;

import com.hypixel.hytale.server.core.universe.PlayerRef;

import static org.junit.jupiter.api.Assertions.*;

class OpenMenuTest {
    private static final TabSpec JOURNAL = new TabSpec("quests:journal", "quests.title", 10, "quests.read");

    @Test
    void checksPermissionAndAvailabilityAgainBeforeOpening() {
        var grants = new HashSet<>(List.of("quests.read"));
        var menu = new OpenMenu((player, node) -> grants.contains(node));
        var available = new AtomicBoolean(true);
        var calls = new AtomicInteger();
        menu.register(JOURNAL, player -> available.get(), player -> calls.incrementAndGet());
        assertEquals(List.of(JOURNAL), menu.visible(null));
        grants.clear();
        assertFalse(menu.activate(null, JOURNAL.id()));
        assertTrue(menu.visible(null).isEmpty());
        grants.add("quests.read");
        available.set(false);
        assertFalse(menu.activate(null, JOURNAL.id()));
        assertTrue(menu.visible(null).isEmpty());
        available.set(true);
        assertTrue(menu.activate(null, JOURNAL.id()));
        assertFalse(menu.activate(null, "unknown:tab"));
        assertEquals(1, calls.get());
    }

    @Test
    void sortsPublicTabsByPriorityThenId() {
        var menu = new OpenMenu((player, node) -> false);
        var first = new TabSpec("z:first", "first", -1, null);
        var second = new TabSpec("a:second", "second", 0, null);
        var third = new TabSpec("b:third", "third", 0, null);
        for (var tab : List.of(third, JOURNAL, second, first)) menu.register(tab, player -> {});
        var snapshot = menu.visible(null);
        assertEquals(List.of(first, second, third), snapshot);
        assertThrows(UnsupportedOperationException.class, snapshot::clear);
    }

    @Test
    void oldHandleCannotRemoveIdenticalReplacement() {
        var menu = new OpenMenu((player, node) -> true);
        TabAction action = player -> {};
        Predicate<PlayerRef> visible = player -> true;
        var handle = menu.register(JOURNAL, visible, action);
        assertThrows(IllegalArgumentException.class, () -> menu.register(JOURNAL, action));
        handle.close();
        assertFalse(menu.activate(null, JOURNAL.id()));
        menu.register(JOURNAL, visible, action);
        handle.close();
        assertTrue(menu.activate(null, JOURNAL.id()));
    }

    @Test
    void shutdownReleasesServiceAndRejectsLateRegistrations() {
        var menu = new OpenMenu();
        try (menu) {
            menu.install();
            assertSame(menu, OpenMenu.get());
            assertThrows(IllegalStateException.class, () -> new OpenMenu().install());
            menu.register(JOURNAL, player -> fail());
        }
        assertThrows(IllegalStateException.class, OpenMenu::get);
        assertThrows(IllegalStateException.class, menu::install);
        assertThrows(IllegalStateException.class, () -> menu.register(JOURNAL, player -> {}));
        assertFalse(menu.activate(null, JOURNAL.id()));
    }

    @Test
    void rejectsMalformedAndPersonalIds() {
        for (String id : List.of("journal", ":key", "mod:", "a:b:c", "shortcut:123", "mod:a b")) {
            assertThrows(IllegalArgumentException.class, () -> new TabSpec(id, "title", 0, null));
        }
    }
}
