package com.martelstudios.openmenu;

import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.server.core.asset.HytaleAssetStore;
import com.hypixel.hytale.server.core.command.system.CommandManager;
import com.hypixel.hytale.server.core.event.events.player.PlayerInputActionEvent;
import com.hypixel.hytale.server.core.permissions.PermissionsModule;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.util.Config;
import com.martelstudios.openmenu.api.OpenMenu;
import com.martelstudios.openmenu.screen.MenuBarProvider;
import com.martelstudios.openmenu.screen.MenuLauncher;
import com.martelstudios.openmenu.screen.MenuOrganizer;
import com.martelstudios.openmenu.screen.MenuPermissions;
import com.martelstudios.openmenu.screen.PageReturns;
import com.martelstudios.openmenu.screen.ShortcutRulesPage;
import com.martelstudios.openmenu.storage.StoredShortcutRules;
import com.martelstudios.openmenu.themes.MenuTheme;
import com.martelstudios.openmenu.themes.MenuThemes;
import com.martelstudios.opensettings.api.KeyHint;
import com.martelstudios.opensettings.api.OpenSettings;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.nio.file.Files;

/** Publishes the menu service and installs the player launcher. */
public final class OpenMenuPlugin extends JavaPlugin {
    static final String OPEN_ACTION = "OpenMenu_OpenMenu";

    private final OpenMenu registry = new OpenMenu();
    private final Config<OpenMenuConfig> config;
    @Nullable
    private AutoCloseable bars;
    private final PageReturns returns = new PageReturns();

    /** Binds the server's shortcut policy before configuration loading. */
    public OpenMenuPlugin(@Nonnull JavaPluginInit init) {
        super(init);
        config = withConfig(OpenMenuConfig.CODEC);
    }

    @Override
    protected void setup() {
        if (Files.notExists(getDataDirectory().resolve("config.json"))) config.save();
        getAssetRegistry().register(HytaleAssetStore.builder(MenuTheme.class, new DefaultAssetMap<>())
                                                    .setPath("OpenMenu/Themes/")
                                                    .setCodec(MenuTheme.CODEC)
                                                    .setKeyFunction(MenuTheme::getId)
                                                    .build());
        SettingsTab.register(registry);
        GameTabs.register(registry);
        var settings = OpenSettings.get();
        var rules = new StoredShortcutRules(settings);
        var policy = config.get().policy().restrict(input -> rules.read().permits(input, OpenMenuPlugin::commandName));
        var launcher = new MenuLauncher(registry, policy, returns);
        var command = new MenuCommand(launcher);
        if (CommandManager.get().resolveCommand("menu") == null) command.addAliases("menu");
        if (getCommandRegistry().registerCommand(command) == null) {
            throw new IllegalStateException("Could not register /omenu");
        }
        PermissionsModule.registerPermission(MenuPermissions.ORGANIZE, HytalePermissionsProvider.GROUP_ADVENTURER);
        PermissionsModule.registerPermission(MenuPermissions.USE_SHORTCUTS, HytalePermissionsProvider.GROUP_ADVENTURER);
        var group = settings.group("openmenu", "openmenu.settings.group", 80, null);
        group.page("themes", "openmenu.settings.themes", 3, HytalePermissionsProvider.GROUP_WORLD_EDITOR)
                .dropdown(MenuThemes.THEME, MenuThemes.THEMES);
        group.page("tabs", "openmenu.screen.heading", 0, HytalePermissionsProvider.GROUP_ADVENTURER)
                .help("openmenu.screen.hint")
                .panel(new MenuOrganizer(registry, policy, false, player -> command.hasPermission(player) && MenuPermissions.mayOrganize(player)));
        var defaults = group.page("tabs-defaults", "openmenu.screen.heading.server", 1, HytalePermissionsProvider.GROUP_WORLD_EDITOR);
        defaults.help("openmenu.screen.hint.server").panel(new MenuOrganizer(registry, policy, true, player -> player.hasPermission(defaults.permission())));
        ShortcutRulesPage.register(group, rules);
        settings.control(new KeyHint(OPEN_ACTION, "openmenu.screen.launcher", command::hasPermission));
        registerInputAction(PlayerInputActionEvent.Started.class, OPEN_ACTION, event -> {
            var player = event.getPlayer();
            var pages = player.getPageManager();
            if (canOpen(pages.getCustomPage() != null, pages.getActiveServersidePage() != null,
                    !player.getWindowManager().getWindows().isEmpty())) {
                CommandManager.get().handleCommand(event.getPlayerRefComponent(), "omenu");
            }
        });
        PermissionsModule.get().refreshVirtualGroups();
        registry.install();
        try {
            bars = OpenSettings.get().registerPageBar(new MenuBarProvider(launcher, registry, command::hasPermission));
            returns.install(this, player -> {
                if (command.hasPermission(player)) launcher.resume(player);
            });
        } catch (RuntimeException failure) {
            shutdown();
            throw failure;
        }
    }

    // The name rules are written against, whichever alias the player typed
    @Nullable
    private static String commandName(@Nonnull String root) {
        var command = CommandManager.get().resolveCommand(root);
        return command == null ? null : command.getName();
    }

    static boolean canOpen(boolean customPage, boolean serverPage, boolean windows) {
        return !customPage && !serverPage && !windows;
    }

    @Override
    protected void shutdown() {
        try {
            returns.close();
            if (bars != null) bars.close();
        } catch (Exception failure) {
            getLogger().atWarning().withCause(failure).log("Could not detach OpenMenu navigation");
        } finally {
            registry.close();
        }
    }
}
