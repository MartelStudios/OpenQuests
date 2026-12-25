package com.martelstudios.openmenu.storage;

import com.martelstudios.opensettings.SettingValues;
import com.martelstudios.opensettings.SettingsRegistry;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.storage.disk.DiskSettingsStorage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

class SettingsPreferencesTest {
    @TempDir Path directory;
    private final UUID player = UUID.randomUUID();
    private final Shortcut shortcut = Shortcut.create("Événements", "events menu");
    private final List<String> order = List.of("quests:journal", shortcut.id(), "absent:tab");

    private OpenSettings open() {
        var values = new SettingValues(new DiskSettingsStorage(directory));
        return new OpenSettings(values, new SettingsRegistry(), event -> {});
    }

    @Test
    void survivesRestartWithoutLeakingAcrossPlayersOrServerDefaults() {
        var settings = open();
        var store = new SettingsPreferences(settings);
        assertTrue(store.save(player, 0, order, List.of(shortcut), Set.of()));
        String raw = settings.read(player, SettingsPreferences.KEY);
        settings.write(null, SettingsPreferences.KEY, raw);
        UUID other = UUID.randomUUID();
        assertEquals(MenuPreferences.EMPTY, store.read(other));
        settings.write(other, SettingsPreferences.KEY, raw);
        assertEquals(MenuPreferences.EMPTY, store.read(other));
        assertTrue(store.save(other, 0, List.of(), List.of(), Set.of()));

        var reopened = new SettingsPreferences(open());
        assertEquals(new MenuPreferences(1, order, List.of(shortcut), Set.of()), reopened.read(player));
        assertEquals(new MenuPreferences(1, List.of(), List.of(), Set.of()), reopened.read(other));
    }

    @Test
    void playersFollowTheServerMenuUntilTheyHaveTheirOwn() {
        var store = new SettingsPreferences(open());
        assertTrue(store.save(null, 0, order, List.of(shortcut), Set.of()));
        var server = new SettingsPreferences(open()).read(null);
        assertEquals(new MenuPreferences(1, order, List.of(shortcut), Set.of()), server);
        assertEquals(server, store.shown(player, true));

        assertTrue(store.save(player, 0, List.of("quests:journal"), List.of(), Set.of()));
        assertEquals(List.of("quests:journal"), store.shown(player, true).order());
        assertEquals(server, store.shown(player, false));

        store.clear(player);
        assertEquals(server, store.shown(player, true));
        store.clear(null);
        assertEquals(MenuPreferences.EMPTY, store.shown(player, true));
    }

    @Test
    void hiddenEntriesAreSavedAndMissingFromOlderMenus() {
        var settings = open();
        var store = new SettingsPreferences(settings);
        assertTrue(store.save(player, 0, order, List.of(shortcut), Set.of("quests:journal")));
        assertEquals(Set.of("quests:journal"), new SettingsPreferences(open()).read(player).hidden());

        String raw = settings.read(player, SettingsPreferences.KEY);
        String older = raw.replace(",\"hidden\":[\"quests:journal\"]", "");
        assertNotEquals(raw, older);
        settings.write(player, SettingsPreferences.KEY, older);
        assertEquals(new MenuPreferences(1, order, List.of(shortcut), Set.of()), store.read(player));
    }

    @Test
    void onlyOneConcurrentWriterCanCommitTheSameRevision() throws Exception {
        var settings = open();
        var store = new SettingsPreferences(settings);
        var start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(() -> {
                start.await();
                return store.save(player, 0, order, List.of(shortcut), Set.of());
            });
            var second = pool.submit(() -> {
                start.await();
                return new SettingsPreferences(settings).save(player, 0, List.of(), List.of(), Set.of());
            });
            start.countDown();
            assertNotEquals(first.get(), second.get());
            assertEquals(first.get() ? order : List.of(), store.read(player).order());
        }
        assertFalse(store.save(player, 0, order, List.of(shortcut), Set.of()));
        assertTrue(store.save(player, 1, order, List.of(shortcut), Set.of()));
        assertEquals(2, store.read(player).revision());
    }

    @Test
    void rejectsMalformedSnapshotsWithoutOverwritingThemOnRead() {
        var settings = open();
        var store = new SettingsPreferences(settings);
        assertTrue(store.save(player, 0, order, List.of(shortcut), Set.of()));
        String raw = settings.read(player, SettingsPreferences.KEY);
        for (String invalid : List.of("{", "null", "{}", raw.replace("quests:journal", "absent:tab"),
                raw.replace("events menu", ""), raw.replace(shortcut.id(), "other:shortcut"))) {
            settings.write(player, SettingsPreferences.KEY, invalid);
            assertEquals(MenuPreferences.EMPTY, store.read(player));
            assertEquals(invalid, settings.read(player, SettingsPreferences.KEY));
        }
        assertTrue(store.save(player, 0, order, List.of(shortcut), Set.of()));
    }

    @Test
    void snapshotsCopyBothListsAndRejectDuplicateShortcuts() {
        var tabs = new ArrayList<>(order);
        var shortcuts = new ArrayList<>(List.of(shortcut));
        var snapshot = new MenuPreferences(1, tabs, shortcuts, Set.of());
        tabs.clear();
        shortcuts.clear();
        assertEquals(order, snapshot.order());
        assertEquals(List.of(shortcut), snapshot.shortcuts());
        assertThrows(UnsupportedOperationException.class, snapshot.order()::clear);
        assertThrows(UnsupportedOperationException.class, snapshot.shortcuts()::clear);
        assertThrows(IllegalArgumentException.class, () -> new MenuPreferences(1, order, List.of(shortcut, shortcut), Set.of()));
    }
}
