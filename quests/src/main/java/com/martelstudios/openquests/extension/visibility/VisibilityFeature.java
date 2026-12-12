package com.martelstudios.openquests.extension.visibility;

import com.hypixel.hytale.server.core.asset.LoadAssetEvent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.models.QuestVisibility;

import javax.annotation.Nonnull;

/**
 * The visibilities written as an object, and their check once the assets are in.
 */
public final class VisibilityFeature {

    private VisibilityFeature() {}

    /**
     * Registers {@code All} and {@code Period}, and refuses at boot a visibility that cannot work.
     */
    public static void register(@Nonnull JavaPlugin plugin) {
        QuestVisibility.TYPES.register(AllVisibility.TYPE, AllVisibility.class, AllVisibility.CODEC);
        QuestVisibility.TYPES.register(PeriodVisibility.TYPE, PeriodVisibility.class, PeriodVisibility.CODEC);

        plugin.getEventRegistry().registerGlobal(LoadAssetEvent.PRIORITY_LOAD_LATE, LoadAssetEvent.class, VisibilityFeature::handleLoadAsset);
    }

    /**
     * Fails the load once per quest whose visibility cannot work, naming the quest.
     */
    static void handleLoadAsset(@Nonnull LoadAssetEvent event) {
        for (OpenQuestAsset asset : OpenQuestAsset.getAssetMap().getAssetMap().values()) {
            String error = asset.getVisibility().validate(asset);
            if (error != null) event.failed(true, "Quest asset '" + asset.getId() + "' has an invalid visibility: " + error);
        }
    }
}
