package com.martelstudios.opensettings;

import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.opensettings.storage.SettingsStorageProvider;
import com.martelstudios.opensettings.storage.disk.DiskSettingsStorageProvider;

import javax.annotation.Nonnull;

/**
 * The plugin's {@code config.json}: where values are stored.
 * <pre>
 * { "Storage": { "Type": "Jdbc", "Url": "jdbc:postgresql://..." } }
 * </pre>
 */
public final class OpenSettingsConfig {

    public static final BuilderCodec<OpenSettingsConfig> CODEC = BuilderCodec.builder(OpenSettingsConfig.class, OpenSettingsConfig::new)
                                                                             .append(new KeyedCodec<>("Storage", SettingsStorageProvider.CODEC), (config, storage) -> config.storage = storage, config -> config.storage)
                                                                             .documentation("Backend for saved settings, defaulting to disk storage.")
                                                                             .add()
                                                                             .documentation("Configures where OpenSettings keeps setting values.")
                                                                             .build();

    private SettingsStorageProvider storage = new DiskSettingsStorageProvider();

    /**
     * @return the configured backend.
     */
    @Nonnull
    public SettingsStorageProvider getStorage() {
        return storage;
    }
}
