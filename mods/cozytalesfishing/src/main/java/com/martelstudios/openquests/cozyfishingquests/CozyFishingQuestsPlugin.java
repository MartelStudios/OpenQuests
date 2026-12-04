package com.martelstudios.openquests.cozyfishingquests;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.cozyfishingquests.cozy.CozyEventBridge;
import com.martelstudios.openquests.cozyfishingquests.quests.aquarium.AquariumFeature;
import com.martelstudios.openquests.cozyfishingquests.quests.fishcatch.CatchFeature;

import javax.annotation.Nonnull;

/** Composes the bridge after OpenQuests and Cozy Tales: Fishing have initialized. */
public final class CozyFishingQuestsPlugin extends JavaPlugin {

    /** Gives Hytale ownership of the bridge's lifecycle and registrations. */
    public CozyFishingQuestsPlugin(@Nonnull JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        super.setup();

        var progression = OpenQuestsServices.installed().getQuestProgressionService();
        var bridge = new CozyEventBridge();
        new CatchFeature(progression).register(bridge);
        new AquariumFeature(progression).register(bridge);
        bridge.install(getEventRegistry());
    }
}
