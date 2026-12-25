package com.martelstudios.openmenu.screen;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.openmenu.api.OpenMenu;
import com.martelstudios.openmenu.domain.CommandPolicy;
import com.martelstudios.openmenu.domain.MenuIds;
import com.martelstudios.openmenu.storage.MenuPreferences;
import com.martelstudios.openmenu.storage.SettingsPreferences;
import com.martelstudios.openmenu.storage.Shortcut;
import com.martelstudios.openmenu.themes.MenuDocuments;
import com.martelstudios.openmenu.themes.MenuThemes;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.SettingsPanel;
import com.martelstudios.opensettings.themes.SettingsDocuments;
import com.martelstudios.opensettings.themes.SettingsThemes;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Edits a menu directly inside the settings screen.
 *
 * @param server whether it is the server's, for players without one of their own, rather than the editing player's
 * @param access who may edit it, checked again on every change
 */
public record MenuOrganizer(@Nonnull OpenMenu registry, @Nonnull CommandPolicy policy, boolean server, @Nonnull Predicate<PlayerRef> access) implements SettingsPanel {

    @Nullable
    private UUID owner(@Nonnull PlayerRef player) {
        return server ? null : player.getUuid();
    }

    @Nonnull
    private MenuPreferences shown(@Nonnull SettingsPreferences preferences, @Nonnull PlayerRef player) {
        return server ? preferences.read(null) : preferences.shown(player.getUuid(), true);
    }

    /** Binds one revision of the player's visible tabs. */
    @Override
    public void render(@Nonnull PlayerRef player, @Nonnull UICommandBuilder ui, @Nonnull String container, @Nonnull Buttons buttons) {
        if (!access.test(player)) return;
        var preferences = new SettingsPreferences(OpenSettings.get());
        var saved = shown(preferences, player);
        boolean shortcuts = MenuPermissions.mayUseShortcuts(player);
        var draft = new MenuDraft(saved, registry.visible(player), shortcuts);
        // The organizer of the menu theme named as the settings', around the settings' own rows
        var documents = MenuThemes.documents(OpenSettings.get().readServer(SettingsThemes.THEME));
        String entry = SettingsThemes.document(SettingsDocuments.ENTRY_ROW);
        var translator = TabTitles.translator(player);
        ui.append(container, documents.get(MenuDocuments.ORGANIZE)).set("#MenuEditor.Visible", shortcuts);
        var ids = draft.visible();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            String row = "#MenuRows[" + i + "] ";
            boolean shortcut = MenuIds.isShortcut(id);
            // A tab belongs to its mod: it moves but never goes away
            ui.append("#MenuRows", entry)
                    .set(row + "#Key.TextSpans", Message.raw(TabTitles.title(draft, id, translator)))
                    .set(row + "#Raise.Disabled", i == 0)
                    .set(row + "#Lower.Disabled", i + 1 == ids.size())
                    .set(row + "#Remove.Disabled", !shortcut);
            boolean hidden = draft.hidden(id);
            ui.append("#MenuRows[" + i + "]", documents.get(MenuDocuments.EYE))
                    .set(row + "#MenuShown.Visible", !hidden)
                    .set(row + "#MenuHidden.Visible", hidden)
                    .set(row + "#MenuHide.TooltipTextSpans", Message.translation(hidden ? "openmenu.screen.show" : "openmenu.screen.hide"));
            bind(buttons, row + "#MenuHide", player, draft, d -> d.toggle(id));
            if (i > 0) bind(buttons, row + "#Raise", player, draft, d -> d.move(id, -1));
            if (i + 1 < ids.size()) bind(buttons, row + "#Lower", player, draft, d -> d.move(id, 1));
            if (shortcut) {
                ui.set(row + "#Choice.TextSpans", Message.raw(draft.commandLine(id)));
                bind(buttons, row + "#Remove", player, draft, d -> d.remove(id));
            }
        }
        bindReset(buttons, player, preferences, saved);
        if (shortcuts) buttons.bind("#MenuAdd", "#MenuTitle.Value", "#MenuCommand.Value",
                "#MenuFeedback", (title, command) -> edit(player, draft, true,
                        d -> d.add(title, command, policy, input -> MenuLauncher.accessFailure(player, input))));
    }

    // Pressed twice when shortcuts would be lost with the menu
    private void bindReset(@Nonnull Buttons buttons, @Nonnull PlayerRef player, @Nonnull SettingsPreferences preferences, @Nonnull MenuPreferences saved) {
        if (preferences.read(owner(player)).revision() == 0) return;

        var kept = server ? List.<Shortcut>of() : preferences.read(null).shortcuts();
        var confirmed = new AtomicBoolean(kept.containsAll(saved.shortcuts()));
        buttons.bindReset(() -> {
            if (!access.test(player)) return Optional.of("openmenu.add.permission");
            if (!shown(preferences, player).equals(saved)) return Optional.of("openmenu.screen.stale");
            if (!confirmed.getAndSet(true)) return Optional.of("openmenu.screen.reset.confirm");
            preferences.clear(owner(player));
            return Optional.empty();
        });
    }

    private void bind(@Nonnull Buttons buttons, @Nonnull String selector, @Nonnull PlayerRef player, @Nonnull MenuDraft draft, @Nonnull Consumer<MenuDraft> change) {
        buttons.bind(selector, null, null, null, (first, second) -> edit(player, draft, false, next -> {
            change.accept(next);
            return Optional.empty();
        }));
    }

    @Nonnull
    private Optional<String> edit(@Nonnull PlayerRef player, @Nonnull MenuDraft drawn, boolean adding,
                                  @Nonnull Function<MenuDraft, Optional<String>> change) {
        boolean shortcuts = MenuPermissions.mayUseShortcuts(player);
        if (!access.test(player) || (adding && !shortcuts)) return Optional.of("openmenu.add.permission");
        var preferences = new SettingsPreferences(OpenSettings.get());
        // The first change copies the server's menu into the player's own
        long revision = preferences.read(owner(player)).revision();
        var saved = shown(preferences, player);
        var tabs = registry.visible(player);
        if (!drawn.current(saved, tabs, shortcuts)) return Optional.of("openmenu.screen.stale");
        var next = new MenuDraft(saved, tabs, shortcuts);
        var error = change.apply(next);
        if (error.isPresent()) return error;
        var value = next.snapshot();
        return preferences.save(owner(player), revision, value.order(), value.shortcuts(), value.hidden())
                ? Optional.empty() : Optional.of("openmenu.screen.failed");
    }
}
