package com.martelstudios.opensettings;

import com.hypixel.hytale.assetstore.map.DefaultAssetMap;
import com.hypixel.hytale.server.core.HytaleServer;
import com.hypixel.hytale.server.core.asset.HytaleAssetStore;
import com.hypixel.hytale.server.core.event.events.player.PlayerConnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.util.Config;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.SettingsChangedEvent;
import com.martelstudios.opensettings.storage.SettingsStorage;
import com.martelstudios.opensettings.storage.SettingsStorageProvider;
import com.martelstudios.opensettings.storage.disk.DiskSettingsStorageProvider;
import com.martelstudios.opensettings.storage.jdbc.JdbcSettingsStorageProvider;
import com.martelstudios.opensettings.themes.SettingsTheme;
import com.martelstudios.opensettings.themes.SettingsThemes;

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
        OpenSettings.install(new OpenSettings(values, new SettingsRegistry(), event ->
            HytaleServer.get().getEventBus().dispatchFor(SettingsChangedEvent.class, event.getNamespace()).dispatch(event)));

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
    }

    @Override
    protected void shutdown() {
        OpenSettings.install(null);
        if (storage != null) storage.close();
    }
}
