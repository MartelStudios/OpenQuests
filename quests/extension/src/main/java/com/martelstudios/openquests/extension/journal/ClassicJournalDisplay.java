package com.martelstudios.openquests.extension.journal;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.opennavigation.events.RouteChangedEvent;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.extension.themes.JournalDisplay;
import com.martelstudios.openquests.extension.themes.Theme;
import com.martelstudios.openquests.extension.themes.ThemeCatalog;
import com.martelstudios.openquests.extension.track.QuestTrackService;

import javax.annotation.Nonnull;
import java.util.Map;

/**
 * The journal as it always was: tabs, chapters as a list or a graph, and a page per quest.
 */
public final class ClassicJournalDisplay implements JournalDisplay {

    /**
     * Version of the element names the journal fills; raised when a document must change for it.
     */
    public static final int CONTRACT = 1;

    private final OpenQuestsServices services;
    private final QuestTrackService tracks;

    /**
     * @param tracks which quests the player tracks, shown on their rows
     */
    public ClassicJournalDisplay(@Nonnull OpenQuestsServices services, @Nonnull QuestTrackService tracks) {
        this.services = services;
        this.tracks = tracks;
    }

    @Nonnull
    @Override
    public String getId() {
        return ThemeCatalog.DEFAULT;
    }

    @Override
    public int getContract() {
        return CONTRACT;
    }

    @Nonnull
    @Override
    public Map<String, String> getDocuments() {
        return JournalDocuments.CLASSIC;
    }

    /**
     * Redraws the page the player already has open rather than sending a new one: opening a custom
     * page dismisses whatever stood there, and the client would lose the scroll with it.
     */
    @Override
    public void show(@Nonnull RouteChangedEvent event, @Nonnull Theme theme) {
        Ref<EntityStore> reference = event.getReference();
        Store<EntityStore> store = reference.getStore();

        Player player = store.getComponent(reference, Player.getComponentType());
        if (player == null) return;

        var pageManager = player.getPageManager();

        if (pageManager.getCustomPage() instanceof QuestPage page) {
            page.navigatedTo(reference, event.getRouter(), event.getRoute());
            return;
        }

        pageManager.openCustomPage(reference, store, new QuestPage(services.getQuestProgressionService(), services.getQuestRewardService(), tracks, event.getPlayer(), event.getRouter(), event.getRoute(), theme));
    }
}
