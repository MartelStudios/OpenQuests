package com.martelstudios.openquests.extension.quests.gather;

import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.core.scopes.player.events.QuestAddedToPlayerStoreEvent;

import javax.annotation.Nonnull;

/**
 * Collect a quantity of an item, however it was obtained. Everything this quest type needs is
 * registered here, so adding a type never means editing the plugin class.
 */
public final class GatherFeature {
    public static final String TYPE_ID = "Gather";

    private GatherFeature() {}

    public static void register(@Nonnull JavaPlugin plugin, @Nonnull OpenQuestsServices services) {
        services.getQuestProgressionService().registerQuestType(TYPE_ID, OpenQuestsGatherAsset.class, OpenQuestsGatherAsset.CODEC, GatherQuestProgression.class, GatherQuestProgression.CODEC);

        plugin.getEntityStoreRegistry().registerSystem(new GatherItemEventSystem(services.getQuestProgressionService()));
        plugin.getEventRegistry().registerGlobal(QuestAddedToPlayerStoreEvent.class, GatherEvents::handleQuestAssignedToPlayer);
    }
}
