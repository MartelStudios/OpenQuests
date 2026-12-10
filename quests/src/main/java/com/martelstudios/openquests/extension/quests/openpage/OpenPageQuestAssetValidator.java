package com.martelstudios.openquests.extension.quests.openpage;

import com.hypixel.hytale.server.core.asset.LoadAssetEvent;
import com.martelstudios.openquests.core.models.OpenQuestAsset;

import javax.annotation.Nonnull;

/**
 * Refuses a missing or malformed pattern at boot: it would otherwise complete anywhere, or nowhere.
 */
public final class OpenPageQuestAssetValidator {

    private OpenPageQuestAssetValidator() {}

    /**
     * Fails the load once per faulty asset, so a pack with several mistakes names them all.
     */
    public static void handleLoadAsset(@Nonnull LoadAssetEvent event) {
        for (OpenQuestAsset asset : OpenQuestAsset.getAssetMap().getAssetMap().values()) {
            if (!(asset instanceof OpenQuestsOpenPageAsset openPage)) continue;

            String error = openPage.findError();
            if (error != null) event.failed(true, "Quest asset '" + asset.getId() + "' " + error);
        }
    }
}
