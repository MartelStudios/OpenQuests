package com.martelstudios.opensettings;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;

import javax.annotation.Nonnull;

/**
 * Entry point of OpenSettings: stores the settings mods declare and draws the screen that edits them.
 */
public class OpenSettingsPlugin extends JavaPlugin {

    private static OpenSettingsPlugin instance;

    public OpenSettingsPlugin(@Nonnull JavaPluginInit init) {
        super(init);
        instance = this;
    }

    /**
     * @return the running plugin.
     */
    @Nonnull
    public static OpenSettingsPlugin get() {
        return instance;
    }
}
