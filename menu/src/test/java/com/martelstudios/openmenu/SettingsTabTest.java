package com.martelstudios.openmenu;

import com.martelstudios.openmenu.api.OpenMenu;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class SettingsTabTest {
    @Test
    void checksLiveCommandsAndSettingsGroupsOnEveryClick() {
        var registry = new OpenMenu();
        var settings = new AtomicBoolean(true);
        var groups = new AtomicBoolean(false);
        var opened = new ArrayList<String>();
        SettingsTab.register(registry, player -> settings.get(), player -> groups.get(),
                player -> opened.add("settings"));
        assertTrue(registry.visible(null).isEmpty());
        groups.set(true);
        assertEquals(1, registry.visible(null).size());
        settings.set(false);
        assertFalse(registry.activate(null, "opensettings:settings"));
        groups.set(false);
        settings.set(true);
        assertFalse(registry.activate(null, "opensettings:settings"));
        groups.set(true);
        assertTrue(registry.activate(null, "opensettings:settings"));
        assertEquals(List.of("settings"), opened);
    }
}
