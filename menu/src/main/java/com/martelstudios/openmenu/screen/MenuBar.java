package com.martelstudios.openmenu.screen;

import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.martelstudios.openmenu.api.TabSpec;
import com.martelstudios.openmenu.domain.TabLoop;
import com.martelstudios.openmenu.storage.MenuPreferences;
import com.martelstudios.openmenu.themes.MenuDocuments;
import com.martelstudios.opensettings.api.PageBar;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/** One page's loop of tabs, the open one in the middle. */
final class MenuBar implements PageBar {
    record State(@Nonnull MenuPreferences saved, @Nonnull List<TabSpec> tabs) {}

    interface Host {
        @Nullable
        State read();
        @Nullable
        String translate(@Nonnull String key);
        boolean activate(@Nonnull String id);
        void menu();
        void refused();
    }

    private static final String MENU = "menu";
    // From left to right, as TabLoop lays the tabs out
    private static final List<String> SLOTS = List.of("#MenuFarLeft", "#MenuLeft", "#MenuCurrent", "#MenuRight", "#MenuFarRight");

    private final String activeId;
    private final Map<String, String> documents;
    private final Host host;
    private final Map<String, String> targets = new HashMap<>();
    @Nullable
    private MenuDraft draft;
    private boolean closed;

    MenuBar(@Nonnull String activeId, @Nonnull Map<String, String> documents, @Nonnull Host host) {
        this.activeId = activeId;
        this.documents = documents;
        this.host = host;
    }

    /** Draws the open tab and its neighbours with fresh tokens scoped to this page. */
    @Override
    public void render(@Nonnull String slot, @Nonnull UICommandBuilder ui, @Nonnull UIEventBuilder events) {
        targets.clear();
        if (closed) return;
        State state = host.read();
        if (state == null) return;
        // Shortcuts stay in the menu: one opens no tab, so it could never come to the middle
        draft = new MenuDraft(state.saved(), state.tabs(), false);
        // The open tab stands in the middle even when hidden, or its page would have no way back to the menu
        var tabs = draft.visible().stream().filter(id -> id.equals(activeId) || !draft.hidden(id)).toList();
        if (!tabs.contains(activeId)) return;

        ui.append(slot, documents.get(MenuDocuments.BAR)).set("#MenuAll.TooltipTextSpans", Message.translation("openmenu.screen.all"));
        bind(events, "#MenuAll", MENU);
        var loop = TabLoop.around(tabs, activeId);
        for (int i = 0; i < TabLoop.SLOTS; i++) {
            String id = loop.get(i);
            String selector = SLOTS.get(i);
            if (id == null) {
                ui.set(selector + ".Visible", false);
                continue;
            }
            String title = TabTitles.title(draft, id, host::translate);
            if (id.equals(activeId)) {
                ui.set(selector + ".TextSpans", Message.raw(title));
                continue;
            }
            TabTitles.write(ui, selector, title);
            bind(events, selector, id);
        }
    }

    private void bind(@Nonnull UIEventBuilder events, @Nonnull String selector, @Nonnull String target) {
        String token = UUID.randomUUID().toString();
        targets.put(token, target);
        events.addEventBinding(CustomUIEventBindingType.Activating, selector,
                EventData.of("Action", ACTION).append("Target", token), false);
    }

    /** Rejects stale snapshots before consulting the host's exit guard. */
    @Override
    @Nonnull
    public Result handle(@Nullable String token, @Nonnull BooleanSupplier mayLeave) {
        String target = targets.get(token);
        if (target == null) return Result.IGNORED;
        State state = host.read();
        if (state == null || !draft.current(state.saved(), state.tabs(), false)) {
            targets.clear();
            return Result.REDRAW;
        }
        if (mayLeave.getAsBoolean()) {
            if (MENU.equals(target)) host.menu();
            else if (!host.activate(target)) host.refused();
        }
        return Result.HANDLED;
    }

    /** Drops all bindings when the host is dismissed. */
    @Override
    public void close() {
        closed = true;
        targets.clear();
        draft = null;
    }
}
