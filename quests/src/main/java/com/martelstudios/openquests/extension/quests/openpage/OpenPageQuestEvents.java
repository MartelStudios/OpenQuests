package com.martelstudios.openquests.extension.quests.openpage;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.opennavigation.events.RouteChangedEvent;
import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.core.stores.QuestStoreComponent;

import javax.annotation.Nonnull;

/**
 * Needs no system: every move in an interface is already an event.
 */
public final class OpenPageQuestEvents {

    private final QuestProgressionService progression;

    public OpenPageQuestEvents(@Nonnull QuestProgressionService progression) {
        this.progression = progression;
    }

    /**
     * Runs on the player's world thread, where their quests are read.
     */
    public void handleRouteChanged(@Nonnull RouteChangedEvent event) {
        Ref<EntityStore> reference = event.getReference();
        if (!reference.isValid()) return;

        QuestStoreComponent questStore = reference.getStore().getComponent(reference, QuestStoreComponent.getComponentType());
        if (questStore == null) return;

        progression.progress(new OpenPageQuestVisitor(event.getPlayer().getUuid(), event.getRouter(), event.getRoute()), questStore.getQuestIds());
    }
}
