package com.martelstudios.openquests.extension.quests.composite;

import com.hypixel.hytale.server.core.asset.LoadAssetEvent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.core.events.QuestLoadedEvent;
import com.martelstudios.openquests.core.events.QuestUnloadedEvent;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.extension.hud.QuestHudService;
import com.martelstudios.openquests.extension.journal.QuestPageService;

import javax.annotation.Nonnull;

/**
 * Composite quest that succeeds once all of its children have completed. Needs no system of its
 * own: it reacts to its children through the events the core already publishes.
 */
public final class CompositeFeature {
    public static final String TYPE_ID = "Composite";

    private CompositeFeature() {}

    public static void register(@Nonnull JavaPlugin plugin, @Nonnull OpenQuestsServices services) {
        services.getQuestProgressionService().registerQuestType(TYPE_ID, OpenQuestsCompositeAsset.class, OpenQuestsCompositeAsset.CODEC, CompositeQuestProgression.class, CompositeQuestProgression.CODEC);

        CompositeSteps steps = new CompositeSteps(services.getQuestProgressionService()::getQuest, OpenQuestAsset::getAsset);
        QuestHudService.register(new CompositeQuestHudRenderer(steps));
        QuestPageService.register(new CompositeQuestPageRenderer(steps));

        CompositeQuestEvents events = new CompositeQuestEvents(services.getQuestProgressionService());
        plugin.getEventRegistry().registerGlobal(QuestLoadedEvent.class, events::handleQuestLoaded);
        plugin.getEventRegistry().registerGlobal(QuestUnloadedEvent.class, events::handleQuestUnloaded);

        // Referencing other assets is what makes this type able to loop, so it validates its own graph
        plugin.getEventRegistry()
              .registerGlobal(LoadAssetEvent.PRIORITY_LOAD_LATE, LoadAssetEvent.class, CompositeQuestAssetValidator::handleLoadAsset);
    }
}
