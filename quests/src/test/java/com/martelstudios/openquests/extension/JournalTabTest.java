package com.martelstudios.openquests.extension;

import com.martelstudios.openmenu.api.OpenMenu;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class JournalTabTest {
    @Test
    void journalFollowsLivePermissionAndPluginLifetime() {
        var menu = new OpenMenu();
        var allowed = new AtomicBoolean(true);
        var opened = new AtomicBoolean();
        var remove = JournalTab.register(menu, player -> allowed.get(), player -> opened.set(true));
        assertEquals("openquests:journal", menu.visible(null).getFirst().id());
        allowed.set(false);
        assertFalse(menu.activate(null, "openquests:journal"));
        assertFalse(opened.get());
        allowed.set(true);
        assertTrue(menu.activate(null, "openquests:journal"));
        assertTrue(opened.get());
        remove.run();
        remove.run();
        assertTrue(menu.visible(null).isEmpty());
    }
}
