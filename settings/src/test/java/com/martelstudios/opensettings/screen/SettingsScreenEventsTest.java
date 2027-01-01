package com.martelstudios.opensettings.screen;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.codecs.EnumCodec;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.martelstudios.opensettings.MemoryStorage;
import com.martelstudios.opensettings.SettingValues;
import com.martelstudios.opensettings.SettingsRegistry;
import com.martelstudios.opensettings.api.Component;
import com.martelstudios.opensettings.api.KeyHint;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.Options;
import com.martelstudios.opensettings.api.Setting;
import com.martelstudios.opensettings.api.SettingsDraft;
import com.martelstudios.opensettings.api.SettingsPage;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider.GROUP_ADVENTURER;
import static com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider.GROUP_WORLD_EDITOR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class SettingsScreenEventsTest {

    @Test
    void failedOrForbiddenSaveKeepsTheDraftForRetry() {
        var storage = new MemoryStorage();
        var service = new OpenSettings(new SettingValues(storage), new SettingsRegistry(), event -> {});
        var draft = service.draft(PLAYER).set(TOP, 60);
        assertEquals("opensettings.screen.refused", SettingsScreenEvents.save(draft, false));
        assertEquals(24, service.read(PLAYER, TOP));
        storage.broken = true;
        assertEquals("opensettings.screen.failed", SettingsScreenEvents.save(draft, true));
        assertEquals(60, draft.pending(TOP).orElseThrow());
        storage.broken = false;
        assertNull(SettingsScreenEvents.save(draft, true));
        assertTrue(draft.isEmpty());
        assertEquals(60, service.read(PLAYER, TOP));
    }

    @Test
    void stayKeepsTheDraftAndDiscardReturnsTheOriginalDestinationWithoutSaving() {
        var exit = new ExitPrompt();
        var draft = settings.draft(PLAYER).set(TOP, 60);
        exit.ask("journal", new UICommandBuilder());
        assertNull(exit.answer(ExitPrompt.Choice.STAY, draft, changes -> fail()));
        assertFalse(exit.isPending());
        assertEquals(60, draft.pending(TOP).orElseThrow());
        exit.ask("journal", new UICommandBuilder());
        assertEquals("journal", exit.answer(ExitPrompt.Choice.DISCARD, draft, changes -> fail()));
        assertTrue(draft.isEmpty());
        assertEquals(24, settings.read(PLAYER, TOP));
    }

    @Test
    void navigationRequiresSuccessfulSave() {
        var exit = new ExitPrompt();
        exit.ask("journal", new UICommandBuilder());
        var storage = new MemoryStorage();
        var service = new OpenSettings(new SettingValues(storage), new SettingsRegistry(), event -> {});
        var draft = service.draft(PLAYER).set(TOP, 60);
        storage.broken = true;
        assertNull(exit.answer(ExitPrompt.Choice.SAVE, draft, changes -> SettingsScreenEvents.save(changes, true) == null));
        assertEquals(60, draft.pending(TOP).orElseThrow());
        storage.broken = false;
        exit.ask("journal", new UICommandBuilder());
        assertEquals("journal", exit.answer(ExitPrompt.Choice.SAVE, draft, changes -> SettingsScreenEvents.save(changes, true) == null));
        assertTrue(draft.isEmpty());
        assertEquals(60, service.read(PLAYER, TOP));
    }

    @Test
    void onlyPagesWithDraftedValuesOfferSave() {
        var group = new SettingsRegistry().group("drafted", "drafted.name", 0, null);
        var immediate = group.page("list", "list", 0, GROUP_WORLD_EDITOR).help("help")
                             .entries(List::of, Options.of(List::of, id -> null), (key, choice) -> true, key -> true, (key, offset) -> true, Setting.server("drafted", "fallback", Codec.STRING, ""));
        assertFalse(SettingsScreenEvents.drafted(immediate));
        assertTrue(SettingsScreenEvents.drafted(group.page("values", "values", 1, GROUP_ADVENTURER).slider(TOP, 0, 100, 1)));
    }

    @Test
    void invalidValueStaysEditable() {
        var checked = TOP.validatedBy(n -> n >= 0);
        var draft = settings.draft(PLAYER).set(checked, -1);
        assertEquals("opensettings.screen.refused", SettingsScreenEvents.save(draft, true));
        assertEquals(-1, draft.pending(checked).orElseThrow());
        draft.discard();
        assertTrue(draft.isEmpty());
    }

    enum Side { LEFT, RIGHT }

    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final Setting<Integer> TOP = Setting.player("openquests", "hud.top", Codec.INTEGER, 24);
    private static final Setting<Side> SIDE = Setting.player("openquests", "hud.side", new EnumCodec<>(Side.class), Side.RIGHT);
    private static final Setting<String> FALLBACK = Setting.server("opendialogues", "display.default", Codec.STRING, "page");
    private static final Setting<Boolean> VISIBLE =Setting.player("openquests", "hud.visible", Codec.BOOLEAN, true);

    private final SettingsRegistry registry = new SettingsRegistry();
    private final OpenSettings settings = new OpenSettings(new SettingValues(new MemoryStorage()), registry, event -> {});
    private final SettingsPage hud = registry.group("openquests", "g", 0, null).page("hud", "k", 0, GROUP_ADVENTURER)
                                             .toggle(VISIBLE)
                                             .slider(TOP, 0, 100, 1)
                                             .dropdown(SIDE, Options.of(Side.class, side -> side.name()));
    private final SettingsPage defaults = registry.group("openquests", "g", 0, null).page("hud-defaults", "k", 0, GROUP_WORLD_EDITOR).slider(TOP, 0, 100, 1);

    @Test
    void valueChangeOnHiddenPageIgnored() {
        SettingsDraft draft = settings.draft(null);

        assertFalse(SettingsScreenEvents.change(defaults, node -> false, 0, null, 40.0, null, draft));
        assertTrue(draft.isEmpty());
    }

    @Test
    void sliderValueOutOfRangeIgnored() {
        SettingsDraft draft = settings.draft(PLAYER);

        assertFalse(SettingsScreenEvents.change(hud, node -> true, 1, null, 101.0, null, draft));
        assertTrue(draft.isEmpty());
    }

    @Test
    void sliderValueInRangeIsDrafted() {
        SettingsDraft draft = settings.draft(PLAYER);

        assertTrue(SettingsScreenEvents.change(hud, node -> true, 1, null, 40.0, null, draft));
        assertEquals(40, draft.pending(TOP).orElseThrow());
    }

    @Test
    void dropdownValueNotInOptionsIgnored() {
        SettingsDraft draft = settings.draft(PLAYER);

        assertFalse(SettingsScreenEvents.change(hud, node -> true, 2, null, null, "7", draft));
        assertFalse(SettingsScreenEvents.change(hud, node -> true, 2, null, null, "LEFT", draft));
        assertTrue(draft.isEmpty());
    }

    @Test
    void dropdownValueIsOptionIndex() {
        SettingsDraft draft = settings.draft(PLAYER);

        assertTrue(SettingsScreenEvents.change(hud, node -> true, 2, null, null, "0", draft));
        assertEquals(Side.LEFT, draft.pending(SIDE).orElseThrow());
    }

    @Test
    void toggleNeedsABoolean() {
        SettingsDraft draft = settings.draft(PLAYER);

        assertFalse(SettingsScreenEvents.change(hud, node -> true, 0, null, 1.0, null, draft));
        assertTrue(SettingsScreenEvents.change(hud, node -> true, 0, false, null, null, draft));
        assertEquals(false, draft.pending(VISIBLE).orElseThrow());
    }

    @Test
    void aKeyIsSwitchedOnlyWhenItHasAHint() {
        KeyHint hint = new KeyHint("Menu", "menu", player -> true);
        settings.control("Other_Dash");
        settings.control(hint);
        SettingsPage keys = registry.find("opensettings-controls", "keys");
        SettingsDraft draft = settings.draft(PLAYER);

        assertFalse(SettingsScreenEvents.change(keys, node -> true, keys.components().indexOf(new Component.Binding("Other_Dash")), false, null, null, draft));
        assertTrue(SettingsScreenEvents.change(keys, node -> true, keys.components().indexOf(new Component.Binding("Menu", hint.setting())), false, null, null, draft));
        assertEquals(false, draft.pending(hint.setting()).orElseThrow());
        assertTrue(SettingsScreenEvents.settingsOf(keys, PLAYER).contains(hint.setting()));
    }

    @Test
    void indexOutsidePageIgnored() {
        assertFalse(SettingsScreenEvents.change(hud, node -> true, 9, true, null, null, settings.draft(PLAYER)));
    }

    @Test
    void adminPageWritesServerLayer() {
        assertNull(SettingsScreenEvents.layer(defaults, PLAYER));
        assertEquals(PLAYER, SettingsScreenEvents.layer(hud, PLAYER));
    }

    @Test
    void resetOfferedOnceTheEditedLayerHoldsAValue() {
        assertFalse(SettingsScreenEvents.resettable(hud, PLAYER, settings));
        assertFalse(SettingsScreenEvents.resettable(defaults, PLAYER, settings));

        settings.write(null, TOP, 40);
        assertFalse(SettingsScreenEvents.resettable(hud, PLAYER, settings));
        assertTrue(SettingsScreenEvents.resettable(defaults, PLAYER, settings));

        settings.write(PLAYER, SIDE, Side.LEFT);
        assertTrue(SettingsScreenEvents.resettable(hud, PLAYER, settings));
    }

    @Test
    void entryAddedWithTheChosenOption() {
        Map<String, String> pairs = new LinkedHashMap<>();
        SettingsPage page = entriesPage(pairs);

        assertTrue(SettingsScreenEvents.add(page, node -> true, 0, " tag:x ", "1"));
        assertEquals(Map.of("tag:x", "chat"), pairs);
    }

    @Test
    void entryAddRefusedWithoutKeyOrValidOption() {
        Map<String, String> pairs = new LinkedHashMap<>();
        SettingsPage page = entriesPage(pairs);

        assertFalse(SettingsScreenEvents.add(page, node -> true, 0, " ", "0"));
        assertFalse(SettingsScreenEvents.add(page, node -> true, 0, "tag:x", "2"));
        assertFalse(SettingsScreenEvents.add(page, node -> true, 0, "tag:x", "page"));
        assertFalse(SettingsScreenEvents.add(page, node -> false, 0, "tag:x", "0"));
        assertTrue(pairs.isEmpty());
    }

    @Test
    void entryRemovedOnlyWithPermission() {
        Map<String, String> pairs = new LinkedHashMap<>(Map.of("tag:x", "page"));
        SettingsPage page = entriesPage(pairs);

        assertFalse(SettingsScreenEvents.remove(page, node -> false, 0, "tag:x"));
        assertFalse(SettingsScreenEvents.remove(hud, node -> true, 0, "tag:x"));
        assertTrue(SettingsScreenEvents.remove(page, node -> true, 0, "tag:x"));
        assertTrue(pairs.isEmpty());
    }

    @Test
    void entryMovedOnlyWhenTheModMovesIt() {
        SettingsPage page = entriesPage(new LinkedHashMap<>(Map.of("tag:x", "page")));

        assertTrue(SettingsScreenEvents.move(page, node -> true, 0, "tag:x", -1));
        assertFalse(SettingsScreenEvents.move(page, node -> true, 0, "tag:y", 1));
        assertFalse(SettingsScreenEvents.move(page, node -> false, 0, "tag:x", 1));
    }

    @Test
    void fallbackStoredAtOnceAndResettable() {
        SettingsPage page = entriesPage(new LinkedHashMap<>());

        assertFalse(SettingsScreenEvents.fallback(page, node -> true, 0, "5", settings, null));
        assertFalse(SettingsScreenEvents.fallback(page, node -> false, 0, "1", settings, null));
        assertTrue(SettingsScreenEvents.fallback(page, node -> true, 0, "1", settings, null));
        assertEquals("chat", settings.readServer(FALLBACK));
        assertTrue(SettingsScreenEvents.resettable(page, PLAYER, settings));
    }

    private SettingsPage entriesPage(Map<String, String> pairs) {
        return registry.group("opendialogues", "g", 0, null).page("rules", "k", 0, GROUP_WORLD_EDITOR)
                       .entries(List::of, Options.of(() -> List.of("page", "chat"), id -> null),
                                (key, choice) -> {
                                    pairs.put(key, choice);
                                    return true;
                                },
                                key -> pairs.remove(key) != null,
                                (key, offset) -> pairs.containsKey(key),
                                FALLBACK);
    }
}
