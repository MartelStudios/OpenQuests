package com.martelstudios.openquests.extension.quests.openpage;

import com.hypixel.hytale.event.EventPriority;
import com.hypixel.hytale.server.core.asset.LoadAssetEvent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.martelstudios.opennavigation.events.RouteChangedEvent;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.extension.hud.QuestHudService;
import com.martelstudios.openquests.extension.journal.navigation.JournalRoutes;

import javax.annotation.Nonnull;

/**
 * Land on a place of an interface built on OpenNavigation.
 */
public final class OpenPageFeature {
    public static final String TYPE_ID = "OpenPage";

    private OpenPageFeature() {}

    /**
     * Registers the type and listens to every interface.
     */
    public static void register(@Nonnull JavaPlugin plugin, @Nonnull OpenQuestsServices services) {
        services.getQuestProgressionService().registerQuestType(TYPE_ID, OpenQuestsOpenPageAsset.class, OpenQuestsOpenPageAsset.CODEC, OpenPageQuestProgression.class, OpenPageQuestProgression.CODEC);

        QuestHudService.register(new OpenPageQuestHudRenderer());

        OpenPageQuestEvents events = new OpenPageQuestEvents(services.getQuestProgressionService());
        plugin.getEventRegistry()
              .registerGlobal(RouteChangedEvent.class, events::handleRouteChanged);
        // A global listener runs after the keyed ones, which would draw the journal before its quest ends
        plugin.getEventRegistry()
              .register(EventPriority.FIRST, RouteChangedEvent.class, JournalRoutes.NAMESPACE, events::handleRouteChanged);

        plugin.getEventRegistry()
              .registerGlobal(LoadAssetEvent.PRIORITY_LOAD_LATE, LoadAssetEvent.class, OpenPageQuestAssetValidator::handleLoadAsset);
    }
}
