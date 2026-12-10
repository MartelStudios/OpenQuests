package com.martelstudios.opensettings.api;

import com.martelstudios.opensettings.MemoryStorage;
import com.martelstudios.opensettings.SettingValues;
import com.martelstudios.opensettings.SettingsRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ControlsPageTest {

    @Test
    void modsShareOnePageAndReloadsAddNothing() {
        SettingsRegistry registry = new SettingsRegistry();
        OpenSettings settings = new OpenSettings(new SettingValues(new MemoryStorage()), registry, event -> {});
        assertTrue(registry.visibleGroups(node -> true).isEmpty());

        settings.control("OpenQuests_OpenJournal");
        settings.control("Other_Dash");
        settings.control("OpenQuests_OpenJournal");

        SettingsPage page = registry.visibleGroups(node -> true).getFirst().pagesFor(node -> true).getFirst();
        assertEquals(List.of(new Component.Binding("OpenQuests_OpenJournal"), new Component.Binding("Other_Dash")),
                     page.components().stream().filter(Component.Binding.class::isInstance).toList());
    }
}
