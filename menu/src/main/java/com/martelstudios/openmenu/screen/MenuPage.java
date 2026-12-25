package com.martelstudios.openmenu.screen;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.common.CommonAssetRegistry;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.openmenu.api.OpenMenu;
import com.martelstudios.openmenu.domain.CommandPolicy;
import com.martelstudios.openmenu.domain.MenuIds;
import com.martelstudios.openmenu.storage.MenuPreferences;
import com.martelstudios.openmenu.storage.SettingsPreferences;
import com.martelstudios.openmenu.themes.MenuDocuments;
import com.martelstudios.opensettings.storage.SettingsStorageException;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Map;

final class MenuPage extends InteractiveCustomUIPage<MenuEvent> {
    private final ShortcutLaunch shortcutLaunch = new ShortcutLaunch();
    private final MenuLauncher launcher;
    private final OpenMenu registry;
    private final CommandPolicy policy;
    private final SettingsPreferences preferences;
    private final Map<String, String> documents;
    private MenuDraft draft;
    @Nullable
    private MenuEvent.Bindings bindings;
    @Nullable
    private String status;

    MenuPage(@Nonnull PlayerRef player, @Nonnull MenuLauncher launcher, @Nonnull OpenMenu registry, @Nonnull CommandPolicy policy, @Nonnull SettingsPreferences preferences,
             @Nonnull Map<String, String> documents) {
        super(player, CustomPageLifetime.CanDismiss, MenuEvent.CODEC);
        this.launcher = launcher;
        this.registry = registry;
        this.policy = policy;
        this.preferences = preferences;
        this.documents = documents;
        reload(null);
    }

    @Nonnull
    ShortcutLaunch shortcutLaunch() {
        return shortcutLaunch;
    }

    /** Only server replacement clears the active page before this callback. */
    @Override
    public void onDismiss(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store) {
        var player = store.getComponent(ref, Player.getComponentType());
        if (player != null && player.getPageManager().getCustomPage() == null) {
            shortcutLaunch.replacing(store.getExternalData().getWorld());
        }
        super.onDismiss(ref, store);
    }

    private void reload(@Nullable String message) {
        var saved = saved();
        draft = new MenuDraft(saved, registry.visible(playerRef), MenuPermissions.mayUseShortcuts(playerRef));
        status = message;
    }

    @Nonnull
    private MenuPreferences saved() {
        return preferences.shown(playerRef.getUuid(), MenuPermissions.mayOrganize(playerRef));
    }

    // The server's menu is one for all, and not everybody may run each of its commands
    private boolean runnable(@Nonnull String shortcut) {
        return draft.runnable(shortcut, policy, command -> MenuLauncher.accessFailure(playerRef, command));
    }

    /** Replaces all bindings whenever the draft changes. */
    @Override
    public void build(@Nonnull Ref<EntityStore> ref, @Nonnull UICommandBuilder ui, @Nonnull UIEventBuilder events, @Nonnull Store<EntityStore> store) {
        bindings = new MenuEvent.Bindings(events);
        ui.append(documents.get(MenuDocuments.LAUNCHER));
        bindings.bind("#CloseButton", "close");
        boolean drawn = MenuTiles.render(ui, documents, draft, TabTitles.translator(playerRef), CommonAssetRegistry::hasCommonAsset, this::runnable,
                (selector, id) -> bindings.bind(selector, "tab", id));
        if (status == null && !drawn) status = "empty";
        if (status != null) showStatus(ui, status);
    }

    /** Only accepts controls from this player's current draw, with live permissions and stored revision. */
    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> ref, @Nonnull Store<EntityStore> store, @Nonnull MenuEvent event) {
        if (!ref.equals(playerRef.getReference()) || bindings == null || !bindings.accepts(event)) return;
        var player = store.getComponent(ref, Player.getComponentType());
        if (player == null || player.getPageManager().getCustomPage() != this) return;
        try {
            var saved = saved();
            if (!draft.current(saved, registry.visible(playerRef), MenuPermissions.mayUseShortcuts(playerRef))) {
                reload("stale");
                rebuild();
                return;
            }
            dispatch(event, saved);
        } catch (SettingsStorageException failure) {
            report("failed");
        }
    }

    private void dispatch(@Nonnull MenuEvent event, @Nonnull MenuPreferences saved) {
        status = null;
        switch (event.action) {
            case "close" -> close();
            case "tab" -> activate(event.id, saved);
            default -> {}
        }
    }

    private void activate(@Nonnull String id, @Nonnull MenuPreferences saved) {
        var navigation = launcher.navigation(playerRef);
        if (!MenuIds.isShortcut(id)) {
            if (!navigation.visit(id)) report("refused");
            return;
        }
        var command = draft.command(saved, id, policy);
        if (command.isEmpty() || !navigation.dispatch(command.get())) report("refused");
    }

    private void report(@Nonnull String key) {
        var ui = new UICommandBuilder();
        showStatus(ui, key);
        sendUpdate(ui, false);
    }

    private static void showStatus(@Nonnull UICommandBuilder ui, @Nonnull String key) {
        ui.set("#MenuStatus.TextSpans", Message.translation("openmenu.screen." + key))
          .set("#MenuStatus.Visible", true);
    }
}
