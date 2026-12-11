package com.martelstudios.openquests.core.models;

import com.hypixel.hytale.server.core.asset.LoadAssetEvent;

import javax.annotation.Nonnull;

/**
 * Refuses at boot a secret that could never be one.
 */
public final class QuestSecretValidator {

    private QuestSecretValidator() {}

    /**
     * Fails the load once per faulty asset, so a pack with several mistakes names them all.
     */
    public static void handleLoadAsset(@Nonnull LoadAssetEvent event) {
        for (OpenQuestAsset asset : OpenQuestAsset.getAssetMap().getAssetMap().values()) {
            String error = asset.getSecret() == null ? null : asset.getSecret().findError();
            if (error != null) event.failed(true, "Quest asset '" + asset.getId() + "' " + error);
        }
    }
}
