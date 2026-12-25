package com.martelstudios.openmenu.screen;

import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.martelstudios.openmenu.api.TabSpec;
import com.martelstudios.openmenu.storage.MenuPreferences;
import com.martelstudios.openmenu.storage.Shortcut;
import com.martelstudios.openmenu.themes.MenuDocuments;
import com.martelstudios.opensettings.api.PageBar;
import com.martelstudios.opensettings.api.PageExitGuard;
import org.bson.BsonDocument;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class MenuBarTest implements MenuBar.Host {
    private final List<TabSpec> tabs = IntStream.rangeClosed(1, 5)
            .mapToObj(i -> new TabSpec("test:" + i, "title" + i, i, null)).toList();
    private final MenuPreferences saved = new MenuPreferences(1, List.of(),
            List.of(new Shortcut("shortcut:one", "Events", "events menu")), Set.of());
    private MenuBar.State state = new MenuBar.State(saved, tabs);
    private final List<String> actions = new ArrayList<>();
    private final MenuBar bar = create(MenuDocuments.CLASSIC);

    private MenuBar create(Map<String, String> documents) {
        return new MenuBar("test:5", documents, this);
    }

    private Map<String, String> draw(MenuBar session, UICommandBuilder ui) {
        var events = new UIEventBuilder();
        session.render("#OpenMenuBar", ui, events);
        var tokens = new HashMap<String, String>();
        for (var event : events.getEvents()) {
            var data = BsonDocument.parse(event.data);
            assertEquals(PageBar.ACTION, data.getString("Action").getValue());
            assertEquals(2, data.size());
            tokens.put(event.selector, data.getString("Target").getValue());
        }
        return tokens;
    }

    private Map<String, String> draw() {
        return draw(bar, new UICommandBuilder());
    }

    private static String text(UICommandBuilder ui, String selector) {
        return Arrays.stream(ui.getCommands()).filter(command -> selector.equals(command.selector))
                .map(command -> BsonDocument.parse(command.data).getString("0").getValue()).findFirst().orElseThrow();
    }

    @Test
    void leavesHiddenTabsOutButNeverTheOpenOne() {
        state = new MenuBar.State(new MenuPreferences(1, List.of(), List.of(), Set.of("test:1", "test:4", "test:5")), tabs);
        var ui = new UICommandBuilder();
        assertEquals(Set.of("#MenuAll", "#MenuLeft", "#MenuRight"), draw(bar, ui).keySet());
        assertEquals("title3", text(ui, "#MenuLeft.Text"));
        assertEquals("title2", text(ui, "#MenuRight.Text"));
    }

    @Test
    void turnsTheLoopRoundTheOpenTabAcrossThemes() {
        for (String prefix : List.of("OpenMenu/Classic/", "ThirdParty/Menu/")) {
            var ui = new UICommandBuilder();
            var tokens = draw(create(MenuDocuments.KEYS.stream().collect(Collectors.toMap(key -> key, key -> prefix + key + ".ui"))), ui);
            assertEquals(prefix + "Bar.ui", ui.getCommands()[0].text);
            assertEquals(Set.of("#MenuAll", "#MenuFarLeft", "#MenuLeft", "#MenuRight", "#MenuFarRight"), tokens.keySet());
            assertEquals("title3", text(ui, "#MenuFarLeft.Text"));
            assertEquals("title4", text(ui, "#MenuLeft.Text"));
            assertEquals("title1", text(ui, "#MenuRight.Text"));
            assertEquals("title2", text(ui, "#MenuFarRight.Text"));
            assertTrue(Arrays.stream(ui.getCommands()).noneMatch(command -> command.data != null && command.data.contains("Events")));
        }
    }

    @Test
    void hidesTheSlotsTooFewTabsLeaveEmpty() {
        state = new MenuBar.State(saved, tabs.subList(3, 5));
        var ui = new UICommandBuilder();
        assertEquals(Set.of("#MenuAll", "#MenuRight"), draw(bar, ui).keySet());
        assertEquals(List.of("#MenuFarLeft.Visible", "#MenuLeft.Visible", "#MenuFarRight.Visible"), Arrays.stream(ui.getCommands())
                .map(command -> command.selector).filter(selector -> selector != null && selector.endsWith(".Visible")).toList());
    }

    @Test
    void drawsNothingOnceTheOpenTabIsGone() {
        state = new MenuBar.State(saved, tabs.subList(0, 4));
        assertTrue(draw().isEmpty());
    }

    @Test
    void asksToLeaveAndRejectsOldOrForeignTokens() {
        var tab = draw().get("#MenuRight");
        assertEquals(PageBar.Result.IGNORED, create(MenuDocuments.CLASSIC).handle(tab, () -> fail()));
        assertEquals(PageBar.Result.HANDLED, bar.handle(tab, () -> false));
        assertTrue(actions.isEmpty());
        bar.handle(tab, () -> true);
        bar.handle(draw().get("#MenuAll"), () -> false);
        bar.handle(draw().get("#MenuAll"), () -> true);
        assertEquals(List.of("test:1", "menu"), actions);
        assertEquals(PageBar.Result.IGNORED, bar.handle(tab, () -> fail()));
        var last = draw().get("#MenuRight");
        bar.close();
        assertTrue(draw().isEmpty());
        assertEquals(PageBar.Result.IGNORED, bar.handle(last, () -> fail()));
    }

    @Test
    void staleStateAndLostPermissionsCannotTriggerNavigation() {
        var original = state;
        for (var changed : List.of(new MenuBar.State(saved, tabs.subList(1, 5)),
                new MenuBar.State(new MenuPreferences(2, List.of(), saved.shortcuts(), Set.of()), tabs))) {
            state = original;
            var token = draw().get("#MenuRight");
            state = changed;
            assertEquals(PageBar.Result.REDRAW, bar.handle(token, () -> fail()));
        }
        state = original;
        String token = draw().get("#MenuRight");
        state = null;
        assertEquals(PageBar.Result.REDRAW, bar.handle(token, () -> fail()));
        assertTrue(draw().isEmpty());
        assertTrue(actions.isEmpty());
    }

    @Test
    void directLauncherRespectsPendingChanges() {
        assertFalse(MenuLauncher.mayLeave((PageExitGuard) () -> false));
        assertTrue(MenuLauncher.mayLeave((PageExitGuard) () -> true));
        assertTrue(MenuLauncher.mayLeave(null));
    }

    /** Returns the current test snapshot. */
    @Override public MenuBar.State read() { return state; }

    /** Uses title keys as labels. */
    @Override public String translate(String key) { return key; }


    /** Records registered tabs. */
    @Override public boolean activate(String id) { return actions.add(id); }

    /** Records returns to the menu. */
    @Override public void menu() { actions.add("menu"); }

    /** Records denied actions. */
    @Override public void refused() { actions.add("refused"); }
}
