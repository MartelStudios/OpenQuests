package com.martelstudios.openquests.extension.quests.useblock;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.martelstudios.openquests.core.OpenQuestsServices;

import javax.annotation.Nonnull;

/**
 * Interact with a block a number of times.
 */
public final class UseBlockFeature {
    public static final String TYPE_ID = "UseBlock";

    private UseBlockFeature() {}

    public static void register(@Nonnull JavaPlugin plugin, @Nonnull OpenQuestsServices services) {
        services.getQuestProgressionService().registerQuestType(TYPE_ID, OpenQuestsUseBlockAsset.class, OpenQuestsUseBlockAsset.CODEC, UseBlockQuestProgression.class, UseBlockQuestProgression.CODEC);

        plugin.getEntityStoreRegistry().registerSystem(new UseBlockEventSystem(services.getQuestProgressionService()));
    }
}
