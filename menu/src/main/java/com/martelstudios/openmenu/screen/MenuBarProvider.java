package com.martelstudios.openmenu.screen;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.openmenu.api.OpenMenu;
import com.martelstudios.openmenu.storage.SettingsPreferences;
import com.martelstudios.openmenu.themes.MenuThemes;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.PageBar;
import com.martelstudios.opensettings.api.PageBarProvider;
import com.martelstudios.opensettings.storage.SettingsStorageException;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Optional;
import java.util.function.Predicate;

/** Supplies a separate navigation session for each compatible host page. */
public final class MenuBarProvider implements PageBarProvider {
    private final MenuLauncher launcher;
    private final OpenMenu registry;
    private final Predicate<PlayerRef> allowed;

    /** Uses the same live permission check as the launcher command. */
    public MenuBarProvider(@Nonnull MenuLauncher launcher, @Nonnull OpenMenu registry, @Nonnull Predicate<PlayerRef> allowed) {
        this.launcher = launcher;
        this.registry = registry;
        this.allowed = allowed;
    }

    /** Resolves documents from the host theme and ties input to this player reference. */
    @Override
    @Nonnull
    public Optional<PageBar> create(@Nonnull PlayerRef player, @Nonnull String activeId, @Nonnull String themeId) {
        var ref = player.getReference();
        if (ref == null || !ref.isValid() || !allowed.test(player)) return Optional.empty();
        // Without its own tab the page keeps the header it draws for itself
        if (registry.visible(player).stream().noneMatch(tab -> tab.id().equals(activeId))) return Optional.empty();
        var navigation = launcher.navigation(player);
        launcher.entered(player, activeId);
        var preferences = new SettingsPreferences(OpenSettings.get());
        var translator = TabTitles.translator(player);
        return Optional.of(new MenuBar(activeId, MenuThemes.documents(themeId), new MenuBar.Host() {
            /** Reads only the original player's current menu and permissions. */
            @Override
            @Nullable
            public MenuBar.State read() {
                if (!ref.isValid() || !ref.equals(player.getReference()) || !allowed.test(player)) return null;
                try {
                    return new MenuBar.State(preferences.shown(player.getUuid(), MenuPermissions.mayOrganize(player)), registry.visible(player));
                } catch (SettingsStorageException failure) {
                    player.sendMessage(Message.translation("openmenu.screen.failed"));
                    return null;
                }
            }

            /** Resolves a registered tab title in the player's language. */
            @Override
            @Nullable
            public String translate(@Nonnull String key) {
                return translator.apply(key);
            }

            /** Rechecks destination permissions before entry. */
            @Override
            public boolean activate(@Nonnull String id) {
                return navigation.visit(id);
            }

            /** Shows every tab, whichever screen came last. */
            @Override
            public void menu() {
                navigation.menu();
            }

            /** Leaves the current host open on refusal. */
            @Override
            public void refused() {
                player.sendMessage(Message.translation("openmenu.screen.refused"));
            }
        }));
    }
}
