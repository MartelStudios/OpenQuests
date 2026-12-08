package com.martelstudios.openseries.cinematictheme;

import com.hypixel.hytale.common.plugin.PluginIdentifier;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.plugin.PluginBase;
import com.hypixel.hytale.server.core.plugin.PluginManager;
import com.martelstudios.openseries.cinematictheme.dialogues.CinematicDialogues;

import javax.annotation.Nonnull;

/**
 * The Cinematic look of OpenQuests and OpenDialogues, both optional.
 * The journal and tracker themes are assets under {@code Server/OpenQuests}: only OpenQuests reads that folder,
 * so without it they stay inert files.
 */
public class CinematicThemePlugin extends JavaPlugin {

    private static final PluginIdentifier OPEN_DIALOGUES = new PluginIdentifier("MartelStudios", "OpenDialogues");

    /**
     * Called by the server's plugin loader.
     */
    public CinematicThemePlugin(@Nonnull JavaPluginInit init) {
        super(init);
    }

    /**
     * An optional dependency sets up first when present, so its state is known here.
     */
    @Override
    protected void setup() {
        // The dialogue classes load only past this check, so a server without OpenDialogues never links them
        if (loaded(OPEN_DIALOGUES)) {
            CinematicDialogues.register();
        } else {
            getLogger().atInfo().log("OpenDialogues is not loaded: the Cinematic dialogue display stays off.");
        }
    }

    private static boolean loaded(@Nonnull PluginIdentifier identifier) {
        PluginBase plugin = PluginManager.get().getPlugin(identifier);
        return plugin != null && plugin.isEnabled();
    }
}
