package com.martelstudios.openquests.livingworldquests;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.martelstudios.openquests.livingworldquests.lwe.LweAvailability;

import javax.annotation.Nonnull;

/** Composes the bridge after its required plugins have initialized. */
public final class LivingWorldQuestsPlugin extends JavaPlugin {

    /** Gives Hytale ownership of the bridge's lifecycle and registrations. */
    public LivingWorldQuestsPlugin(@Nonnull JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void start() {
        super.start();

        // LWE installs its API in setup. Check it at start, after codec registration and asset loading.
        if (!LweAvailability.ready()) {
            getLogger().atWarning().log("Living World Events integration API version 1 is unavailable.");
        }
    }
}
