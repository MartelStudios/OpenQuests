package com.martelstudios.openmenu.screen;

import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.martelstudios.openmenu.api.TabSpec;
import com.martelstudios.openmenu.storage.MenuPreferences;
import com.martelstudios.openmenu.storage.Shortcut;
import com.martelstudios.openmenu.themes.MenuDocuments;
import org.bson.BsonDocument;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class MenuScreenTest {
    @Test
    void sortsTabsIntoTilesAndShortcutsUnderThem() {
        var ui = new UICommandBuilder();
        var bound = new ArrayList<String>();
        var draft = new MenuDraft(new MenuPreferences(0, List.of("shortcut:hidden", "shortcut:one", "test:off", "test:journal"),
                List.of(new Shortcut("shortcut:one", "Events", "events menu"), new Shortcut("shortcut:hidden", "Admin", "op")), Set.of("test:off")),
                List.of(new TabSpec("test:off", "test.off", 0, null), new TabSpec("test:journal", "test.title", 0, null, "Icons/Book.png"), new TabSpec("test:missing", "test.missing", 1, null, "Icons/Gone.png")), true);
        MenuTiles.render(ui, MenuDocuments.CLASSIC, draft, key -> key.equals("test.title") ? "Journal" : null, "Icons/Book.png"::equals, "shortcut:one"::equals,
                (selector, target) -> bound.add(selector + "=" + target));
        assertEquals("Events", text(ui, "#MenuShortcuts[0].Text"));
        assertEquals("Icons/Book.png", text(ui, "#MenuTabs[0] #MenuIcon.AssetPath"));
        assertTrue(Arrays.stream(ui.getCommands()).noneMatch(command -> "#MenuTabs[1] #MenuIcon.AssetPath".equals(command.selector)));
        assertEquals(List.of("#MenuShortcuts[0]=shortcut:one", "#MenuTabs[0]=test:journal", "#MenuTabs[1]=test:missing"), bound);
    }

    @Test
    void aMenuLeftWithNothingToDrawSaysSo() {
        var draft = new MenuDraft(new MenuPreferences(0, List.of("test:off", "shortcut:denied"), List.of(new Shortcut("shortcut:denied", "Admin", "op")), Set.of("test:off")),
                List.of(new TabSpec("test:off", "test.off", 0, null)), true);
        assertFalse(MenuTiles.render(new UICommandBuilder(), MenuDocuments.CLASSIC, draft, key -> null, icon -> false, id -> false, (selector, target) -> {}));
        assertTrue(MenuTiles.render(new UICommandBuilder(), MenuDocuments.CLASSIC, draft, key -> null, icon -> false, id -> true, (selector, target) -> {}));
    }

    private static String text(UICommandBuilder ui, String selector) {
        return Arrays.stream(ui.getCommands()).filter(command -> selector.equals(command.selector))
                .map(command -> BsonDocument.parse(command.data).getString("0").getValue()).findFirst().orElseThrow();
    }

    @Test
    void ignoresUnboundTargetsReplaysAndInjectedCommandFields() {
        var bindings = new MenuEvent.Bindings(new UIEventBuilder());
        bindings.bind("#Tab", "tab", "test:one");
        var event = new MenuEvent();
        event.action = "tab";
        event.id = "test:one";
        assertFalse(bindings.accepts(event));
        event.revision = bindings.revision;
        assertTrue(bindings.accepts(event));
        event.command = "/events menu";
        assertFalse(bindings.accepts(event));
        event.command = null;
        event.id = "test:other";
        assertFalse(bindings.accepts(event));
        event.id = "test:one";
        event.action = "remove";
        assertFalse(bindings.accepts(event));
        event.action = "tab";
        var next = new MenuEvent.Bindings(new UIEventBuilder());
        next.bind("#Tab", "tab", "test:one");
        assertFalse(next.accepts(event));
    }

    @Test
    void captionsKeepSurrogatePairsIntact() {
        assertEquals("123456789012🌍…", TabTitles.caption("123456789012🌍ab"));
        assertEquals("Journal", TabTitles.caption("Journal"));
    }
}
