package com.martelstudios.openquests.extension.constraints.location;

import com.hypixel.hytale.server.core.event.events.player.AddPlayerToWorldEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.core.constraints.QuestConstraint;
import com.martelstudios.openquests.extension.journal.QuestPageService;

import javax.annotation.Nonnull;

/**
 * Quests that only move in one place: a world named alike, or an area around a position.
 */
public final class LocationConstraintsFeature {
    public static final String IN_WORLD_TYPE_ID = "InWorld";
    public static final String NEAR_POSITION_TYPE_ID = "NearPosition";

    private LocationConstraintsFeature() {}

    /**
     * Registers both constraints under their type ids, how the journal describes them, and what
     * fails a quest its player walks out of.
     */
    public static void register(@Nonnull JavaPlugin plugin, @Nonnull OpenQuestsServices services) {
        QuestConstraint.CODEC.register(IN_WORLD_TYPE_ID, OpenQuestsInWorldConstraint.class, OpenQuestsInWorldConstraint.CODEC);
        QuestConstraint.CODEC.register(NEAR_POSITION_TYPE_ID, OpenQuestsNearPositionConstraint.class, OpenQuestsNearPositionConstraint.CODEC);

        QuestPageService.register(new InWorldRenderer());
        QuestPageService.register(new NearPositionRenderer());

        InWorldLeaveTracker leaveTracker = new InWorldLeaveTracker(services.getQuestProgressionService());
        plugin.getEventRegistry().registerGlobal(AddPlayerToWorldEvent.class, leaveTracker::handleAddPlayerToWorld);
        plugin.getEventRegistry().registerGlobal(PlayerDisconnectEvent.class, leaveTracker::handlePlayerDisconnect);
    }
}
