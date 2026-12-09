package com.martelstudios.openquests.extension.settings;

import com.martelstudios.opensettings.SettingValues;
import com.martelstudios.opensettings.SettingsRegistry;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.storage.disk.DiskSettingsStorage;

import javax.annotation.Nonnull;
import java.nio.file.Path;

/**
 * Installs an OpenSettings over files in {@code directory}, as the running plugin would.
 */
public final class InstalledSettings {

    private InstalledSettings() {}

    @Nonnull
    public static OpenSettings install(@Nonnull Path directory) {
        OpenSettings settings = new OpenSettings(new SettingValues(new DiskSettingsStorage(directory)), new SettingsRegistry(), event -> {});
        OpenSettings.install(settings);
        return settings;
    }
}
