package com.martelstudios.openquests.livingworldquests.constraints;

import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.event.EventPriority;
import com.hypixel.hytale.event.IEventRegistry;
import com.hypixel.hytale.server.core.event.events.player.AddPlayerToWorldEvent;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.openquests.core.constraints.QuestConstraint;
import com.martelstudios.openquests.core.scopes.player.events.QuestAddedToPlayerStoreEvent;
import com.martelstudios.openquests.core.stores.QuestStoreComponent;
import com.martelstudios.openquests.extension.journal.QuestPageService;
import com.martelstudios.openquests.livingworldquests.run.RunEndSettlement;

import java.util.List;

/** Wires the run constraint's decoding, journal text and cleanup lifecycle. */
public final class DuringRunFeature {

    private final RunQuestEnder ender;
    private final ComponentType<EntityStore, QuestStoreComponent> storeType;
    private volatile boolean reconcileOnArrival;

    /** Reuses the core index that is populated before a player enters a world. */
    public DuringRunFeature(RunQuestEnder ender, ComponentType<EntityStore, QuestStoreComponent> storeType) {
        this.ender = ender;
        this.storeType = storeType;
    }

    /** Keeps the constraint and its journal text available during asset loading. */
    public void registerCodec() {
        QuestConstraint.CODEC.register("LivingWorldQuestsDuringRun", LivingWorldQuestsDuringRunConstraint.class,
            LivingWorldQuestsDuringRunConstraint.CODEC);
        QuestPageService.register(new DuringRunRenderer());
    }

    /** Starts handling endings immediately and defers absence checks until world startup. */
    public void listen(RunEndSettlement settlement, IEventRegistry registry) {
        settlement.subscribe(ender);
        registry.registerGlobal(EventPriority.LAST, AddPlayerToWorldEvent.class, this::onArrival);
        registry.registerGlobal(EventPriority.LATE, QuestAddedToPlayerStoreEvent.class, this::onAssigned);
    }

    /** Reconciles startup quests once the API has had time to publish resumed runs. */
    public void reconcileAfterBoot() {
        reconcileOnArrival = true;
        ender.reconcileLoaded();
    }

    private void onArrival(AddPlayerToWorldEvent event) {
        if (!reconcileOnArrival) return;

        var quests = event.getHolder().getComponent(storeType);
        if (quests != null) ender.reconcile(quests.getQuestIds());
    }

    private void onAssigned(QuestAddedToPlayerStoreEvent event) {
        if (reconcileOnArrival && RunQuestGate.constrained(event.getQuest().getAsset())) {
            ender.reconcile(List.of(event.getQuest().getId()));
        }
    }
}
