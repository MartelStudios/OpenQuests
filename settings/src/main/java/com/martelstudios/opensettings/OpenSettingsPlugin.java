package com.martelstudios.opensettings;

import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.asset.HytaleAssetStore;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.event.events.player.PlayerConnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.core.util.Config;
import com.martelstudios.opennavigation.events.RouteChangedEvent;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.SettingsChangedEvent;
import com.martelstudios.opensettings.screen.SettingsCommand;
import com.martelstudios.opensettings.screen.SettingsRoutes;
import com.martelstudios.opensettings.screen.SettingsScreen;
import com.martelstudios.opensettings.screen.ThemeCardsPanel;
import com.martelstudios.opensettings.storage.SettingsStorage;
import com.martelstudios.opensettings.storage.SettingsStorageProvider;
import com.martelstudios.opensettings.storage.disk.DiskSettingsStorageProvider;
import com.martelstudios.opensettings.storage.jdbc.JdbcSettingsStorageProvider;
import com.martelstudios.opensettings.themes.SettingsTheme;
import com.martelstudios.opensettings.themes.SettingsThemes;
import com.martelstudios.opensettings.themes.ThemeCards;

import javax.annotation.Nonnull;
import java.nio.file.Files;

/**
 * Entry point of OpenSettings: stores the settings mods declare and draws the screen that edits them.
 */
public class OpenSettingsPlugin extends JavaPlugin {

    private static OpenSettingsPlugin instance;

    private final Config<OpenSettingsConfig> config;
    private SettingsStorage storage;
    private SettingValues values;

    public OpenSettingsPlugin(@Nonnull JavaPluginInit init) {
        super(init);
        // Before the config is read, since what it names under "Storage" is resolved through this
        SettingsStorageProvider.CODEC.register("Disk", DiskSettingsStorageProvider.class, DiskSettingsStorageProvider.CODEC);
        SettingsStorageProvider.CODEC.register("Jdbc", JdbcSettingsStorageProvider.class, JdbcSettingsStorageProvider.CODEC);

        config = withConfig(OpenSettingsConfig.CODEC);
        instance = this;
    }

    /**
     * @return the running plugin.
     */
    @Nonnull
    public static OpenSettingsPlugin get() {
        return instance;
    }

    @Override
    protected void setup() {
        // Written once so a server owner sees the shape of the file
        if (!Files.exists(getDataDirectory().resolve("config.json"))) config.save();

        storage = config.get().getStorage().create(getDataDirectory());
        values = new SettingValues(storage);
        SettingsRegistry registry = new SettingsRegistry();
        OpenSettings.install(new OpenSettings(values, registry, event ->
            HytaleServer.get().getEventBus().dispatchFor(SettingsChangedEvent.class, event.getNamespace()).dispatch(event),
            player -> SettingsCommand.open(registry, player)));

        getEventRegistry().registerGlobal(PlayerConnectEvent.class, event -> values.load(event.getPlayerRef().getUuid()));
        getEventRegistry().registerGlobal(PlayerDisconnectEvent.class, event -> values.unload(event.getPlayerRef().getUuid()));

        getAssetRegistry().register(HytaleAssetStore.builder(SettingsTheme.class, new DefaultAssetMap<>())
                                                    .setPath("OpenSettings/Themes/")
                                                    .setCodec(SettingsTheme.CODEC)
                                                    .setKeyFunction(SettingsTheme::getId)
                                                    .build());

        OpenSettings.get().group(SettingsThemes.NAMESPACE, "opensettings.settings.group", 100, null)
                    .page("appearance", "opensettings.settings.appearance", 0, HytalePermissionsProvider.GROUP_WORLD_EDITOR)
                    .dropdown(SettingsThemes.THEME, SettingsThemes.THEMES);
        // Beside Controls, the other page every mod shares
        OpenSettings.get().group("opensettings-themes", "opensettings.settings.themes", 89, null)
                    .page("cards", "opensettings.settings.themes.cards", 0, HytalePermissionsProvider.GROUP_WORLD_EDITOR)
                    .help("opensettings.settings.themes.help")
                    .panel(new ThemeCardsPanel(new ThemeCards(registry, OpenSettings.get(), () -> SettingsTheme.getAssetMap().getAssetMap().values())));

        getCommandRegistry().registerCommand(new SettingsCommand(registry));
        getEventRegistry().register(RouteChangedEvent.class, SettingsRoutes.NAMESPACE, event -> show(event, registry));
    }

    /**
     * Redraws the screen already open rather than sending a new one, which would dismiss it first.
     */
    private static void show(@Nonnull RouteChangedEvent event, @Nonnull SettingsRegistry registry) {
        Ref<EntityStore> reference = event.getReference();
        Store<EntityStore> store = reference.getStore();
        Player player = store.getComponent(reference, Player.getComponentType());
        if (player == null) return;

        if (player.getPageManager().getCustomPage() instanceof SettingsScreen screen) screen.navigatedTo(event.getRoute());
        else player.getPageManager().openCustomPage(reference, store, new SettingsScreen(event.getPlayer(), registry, event.getRoute()));
    }

    @Override
    protected void shutdown() {
        OpenSettings.install(null);
        if (storage != null) storage.close();
    }
}
