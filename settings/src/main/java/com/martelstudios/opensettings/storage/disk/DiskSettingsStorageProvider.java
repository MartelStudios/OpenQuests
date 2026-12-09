package com.martelstudios.opensettings.storage.disk;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.martelstudios.opensettings.storage.SettingsStorage;
import com.martelstudios.opensettings.storage.SettingsStorageProvider;

import javax.annotation.Nonnull;
import java.nio.file.Path;

/**
 * The default backend: JSON files in the plugin's data directory.
 */
public final class DiskSettingsStorageProvider implements SettingsStorageProvider {

    public static final BuilderCodec<DiskSettingsStorageProvider> CODEC = BuilderCodec.builder(DiskSettingsStorageProvider.class, DiskSettingsStorageProvider::new)
                                                                                      .documentation("Stores settings in JSON files in the plugin's data directory.")
                                                                                      .build();

    @Nonnull
    @Override
    public SettingsStorage create(@Nonnull Path dataDirectory) {
        return new DiskSettingsStorage(dataDirectory);
    }

    @Override
    public String toString() {
        return "Disk";
    }
}
