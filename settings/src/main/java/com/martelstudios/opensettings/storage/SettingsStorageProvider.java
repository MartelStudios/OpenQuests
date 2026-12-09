package com.martelstudios.opensettings.storage;

import com.hypixel.hytale.codec.lookup.BuilderCodecMapCodec;

import javax.annotation.Nonnull;
import java.nio.file.Path;

/**
 * A storage backend as the config names it, by its {@code Type}: {@code Disk} or {@code Jdbc}.
 */
public interface SettingsStorageProvider {

    BuilderCodecMapCodec<SettingsStorageProvider> CODEC = new BuilderCodecMapCodec<>("Type");

    /**
     * Opens the storage.
     *
     * @param dataDirectory the plugin's data directory, where a disk storage keeps its files
     */
    @Nonnull
    SettingsStorage create(@Nonnull Path dataDirectory);
}
