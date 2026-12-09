package com.martelstudios.opensettings;

import com.hypixel.hytale.codec.Codec;
import com.martelstudios.opensettings.api.Component;
import com.martelstudios.opensettings.api.Setting;
import com.martelstudios.opensettings.api.SettingsGroup;
import com.martelstudios.opensettings.api.SettingsPage;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import static com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider.GROUP_ADVENTURER;
import static com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider.GROUP_WORLD_EDITOR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsRegistryTest {

    private static final Setting<Integer> TOP = Setting.player("openquests", "hud.top", Codec.INTEGER, 24);

    private final SettingsRegistry registry = new SettingsRegistry();

    /** What a player holding only the adventurer group may see. */
    private Predicate<String> adventurer() {
        Set<String> granted = Set.of(registry.find("openquests", "hud").permission());
        return granted::contains;
    }

    private static List<String> names(List<SettingsGroup> groups) {
        return groups.stream().map(SettingsGroup::namespace).toList();
    }

    @Test
    void groupsSortByOrderThenNamespace() {
        registry.group("opendialogues", "opendialogues.settings.group", 10, null).page("display", "k", 0, GROUP_ADVENTURER);
        registry.group("zeta", "zeta.group", 0, null).page("main", "k", 0, GROUP_ADVENTURER);
        registry.group("openquests", "openquests.settings.group", 0, null).page("hud", "k", 0, GROUP_ADVENTURER);

        assertEquals(List.of("openquests", "zeta", "opendialogues"), names(registry.visibleGroups(node -> true)));
    }

    @Test
    void adminPageHiddenFromAdventurer() {
        SettingsGroup group = registry.group("openquests", "openquests.settings.group", 0, null);
        group.page("themes", "k", 1, GROUP_WORLD_EDITOR);
        group.page("hud", "k", 0, GROUP_ADVENTURER);

        List<SettingsPage> pages = registry.visibleGroups(adventurer()).getFirst().pagesFor(adventurer());
        assertEquals(List.of("hud"), pages.stream().map(SettingsPage::key).toList());
    }

    @Test
    void groupWithOnlyAdminPagesHidden() {
        registry.group("openquests", "openquests.settings.group", 0, null).page("hud", "k", 0, GROUP_ADVENTURER);
        registry.group("opensettings", "opensettings.settings.group", 0, null).page("appearance", "k", 0, GROUP_WORLD_EDITOR);

        assertEquals(List.of("openquests"), names(registry.visibleGroups(adventurer())));
    }

    @Test
    void redeclaringGroupReplacesPages() {
        registry.group("openquests", "openquests.settings.group", 0, null).page("hud", "k", 0, GROUP_ADVENTURER).slider(TOP, 0, 100, 1);
        registry.group("openquests", "openquests.settings.group", 0, null).page("hud", "k", 0, GROUP_ADVENTURER);

        SettingsGroup group = registry.visibleGroups(node -> true).getFirst();
        assertEquals(1, registry.visibleGroups(node -> true).size());
        assertEquals(1, group.pagesFor(node -> true).size());
        assertTrue(group.pagesFor(node -> true).getFirst().components().isEmpty());
    }

    @Test
    void adminPageEditsServerDefault() {
        SettingsGroup group = registry.group("openquests", "openquests.settings.group", 0, null);

        assertTrue(group.page("hud-defaults", "k", 0, GROUP_WORLD_EDITOR).editsServerDefault());
        assertFalse(group.page("hud", "k", 0, GROUP_ADVENTURER).editsServerDefault());
    }

    @Test
    void sliderRejectsMinAboveMax() {
        SettingsPage page = registry.group("openquests", "openquests.settings.group", 0, null).page("hud", "k", 0, GROUP_ADVENTURER);

        assertThrows(IllegalArgumentException.class, () -> page.slider(TOP, 10, 0, 1));
    }

    @Test
    void componentsKeepDeclarationOrder() {
        SettingsPage page = registry.group("openquests", "openquests.settings.group", 0, null).page("hud", "k", 0, GROUP_ADVENTURER)
                                    .title("openquests.settings.hud.title")
                                    .slider(TOP, 0, 100, 1);

        assertInstanceOf(Component.Title.class, page.components().get(0));
        assertInstanceOf(Component.Slider.class, page.components().get(1));
    }

    @Test
    void pagePermissionNamesNamespaceAndKey() {
        SettingsPage page = registry.group("openquests", "openquests.settings.group", 0, null).page("hud-defaults", "k", 0, GROUP_WORLD_EDITOR);

        assertEquals("opensettings.page.openquests.hud-defaults", page.permission());
    }
}
