package com.martelstudios.openmenu.screen;

import com.martelstudios.openmenu.api.TabSpec;
import com.martelstudios.openmenu.domain.CommandPolicy;
import com.martelstudios.openmenu.storage.MenuPreferences;
import com.martelstudios.openmenu.storage.Shortcut;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class MenuDraftTest {
    private final CommandPolicy policy = new CommandPolicy(Set.of("events menu"));
    private final Shortcut personal = Shortcut.create("Events", "/events menu");
    private final List<TabSpec> tabs = IntStream.range(0, 5)
            .mapToObj(i -> new TabSpec("test:" + i, "test.tab" + i, i, null)).toList();
    private final MenuPreferences saved = new MenuPreferences(3,
            List.of("test:1", "hidden:tab", personal.id(), "test:0"), List.of(personal), Set.of());
    private final MenuDraft draft = new MenuDraft(saved, tabs, true);

    @Test
    void ordersAndMovesOnlyVisibleEntriesWithoutLosingHiddenPositions() {
        assertEquals(List.of("test:1", personal.id(), "test:0", "test:2", "test:3", "test:4"), draft.visible());
        draft.move(personal.id(), -1);
        assertEquals(List.of(personal.id(), "hidden:tab", "test:1"), draft.snapshot().order().subList(0, 3));
        assertEquals(saved.shortcuts(), draft.snapshot().shortcuts());
    }

    @Test
    void hidesAndShowsEntriesWithoutMovingThem() {
        var before = draft.visible();
        draft.toggle("test:0");
        draft.toggle(personal.id());
        assertTrue(draft.hidden("test:0"));
        assertEquals(before, draft.visible());
        assertEquals(Set.of("test:0", personal.id()), draft.snapshot().hidden());
        draft.toggle("test:0");
        draft.remove(personal.id());
        assertEquals(Set.of(), draft.snapshot().hidden());
    }

    @Test
    void onlySavedPersonalCommandsOnTheLiveAllowlistCanRun() {
        assertEquals("events menu", draft.command(saved, personal.id(), policy).orElseThrow());
        assertTrue(draft.command(saved, "test:1", policy).isEmpty());
        assertTrue(draft.command(saved, personal.id(), new CommandPolicy(Set.of())).isEmpty());
        assertEquals("openmenu.add.rule", draft.add("Bad", "events menu extra", policy, c -> null).orElseThrow());
        assertEquals("openmenu.add.title", draft.add("Bad\nname", "events menu", policy, c -> null).orElseThrow());
        assertTrue(draft.add("New", "/events menu", policy, c -> null).isEmpty());
        var added = draft.snapshot().shortcuts().getLast();
        assertTrue(draft.command(saved, added.id(), policy).isEmpty());
        draft.remove(added.id());
        draft.remove("test:1");
        assertTrue(draft.visible().contains("test:1"));
        assertFalse(draft.snapshot().order().contains(added.id()));
    }

    @Test
    void explainsRefusalsWithoutMutatingTheDraft() {
        var before = draft.snapshot();
        assertEquals("openmenu.add.format", draft.add("Bad", "events  menu", policy,
                command -> fail("Malformed commands must not reach the registry")).orElseThrow());
        assertEquals("openmenu.add.unknown", draft.add("Missing", "missing", policy,
                command -> CommandPolicy.Failure.UNKNOWN).orElseThrow());
        assertEquals("openmenu.add.permission", draft.add("Admin", "events menu", policy,
                command -> CommandPolicy.Failure.PERMISSION).orElseThrow());
        assertEquals("openmenu.add.rule", draft.add("Blocked", "events other", policy, c -> null).orElseThrow());
        assertEquals(before, draft.snapshot());
    }

    @Test
    void appliesRuleChangesToSavedShortcutsAndNewEntries() {
        var allowed = new AtomicBoolean(true);
        var live = policy.restrict(command -> allowed.get());
        assertTrue(draft.command(saved, personal.id(), live).isPresent());
        allowed.set(false);
        assertFalse(draft.runnable(personal.id(), live, command -> null));
        assertTrue(draft.command(saved, personal.id(), live).isEmpty());
        assertEquals("openmenu.add.rule", draft.add("Again", "/events menu", live, c -> null).orElseThrow());
        allowed.set(true);
        assertTrue(draft.runnable(personal.id(), live, command -> null));
        assertFalse(draft.runnable(personal.id(), live, command -> CommandPolicy.Failure.PERMISSION));
        assertTrue(draft.add("Again", "/events menu", live, c -> null).isEmpty());
        assertEquals("events menu", draft.snapshot().shortcuts().getLast().command());
    }

    @Test
    void rejectsConflictsRevocationsAndForeignData() {
        var changed = new MenuPreferences(4, saved.order(), saved.shortcuts(), Set.of());
        assertFalse(draft.current(changed, tabs, true));
        assertFalse(draft.current(saved, tabs.reversed(), true));
        assertFalse(draft.current(saved, tabs, false));
        assertTrue(draft.command(changed, personal.id(), policy).isEmpty());
        var other = new MenuPreferences(3, List.of(), List.of(), Set.of());
        assertTrue(draft.command(other, personal.id(), policy).isEmpty());
        var restricted = new MenuDraft(saved, tabs, false);
        assertFalse(restricted.visible().contains(personal.id()));
        assertEquals("openmenu.add.permission", restricted.add("Events", "events menu", policy, c -> null).orElseThrow());
        restricted.remove(personal.id());
        assertEquals(saved.shortcuts(), restricted.snapshot().shortcuts());
        assertTrue(restricted.command(saved, personal.id(), policy).isEmpty());
    }
}
