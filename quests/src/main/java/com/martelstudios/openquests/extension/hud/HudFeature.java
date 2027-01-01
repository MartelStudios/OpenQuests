package com.martelstudios.openquests.extension.hud;

import com.hypixel.hytale.server.core.event.events.player.PlayerConnectEvent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.martelstudios.openquests.extension.themes.QuestThemes;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.core.events.QuestStateChangedEvent;
import com.martelstudios.openquests.core.events.QuestLoadedEvent;
import com.martelstudios.openquests.core.events.QuestUnloadedEvent;
import com.martelstudios.openquests.core.events.QuestUpdatedEvent;
import com.martelstudios.openquests.core.scopes.player.events.QuestAddedToPlayerStoreEvent;
import com.martelstudios.openquests.core.scopes.player.events.QuestRemovedFromPlayerStoreEvent;
import com.martelstudios.openquests.extension.hud.commands.HudCommand;
import com.martelstudios.openquests.extension.settings.QuestSettings;
import com.martelstudios.openquests.extension.track.QuestTrackService;
import com.martelstudios.openquests.extension.track.events.QuestTrackedEvent;
import com.martelstudios.openquests.extension.track.events.QuestUntrackedEvent;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.SettingsChangedEvent;

import javax.annotation.Nonnull;

/**
 * The tracker panel listing a player's in-progress quests. A presentation choice rather than part
 * of the quest system, so a server wanting its own UI simply leaves this one out.
 */
public final class HudFeature {

    private HudFeature() {}

    /**
     * Registers the Classic display and draws the tracker through whichever display the server's theme dresses.
     */
    public static void register(@Nonnull JavaPlugin plugin, @Nonnull OpenQuestsServices services, @Nonnull QuestTrackService tracks, @Nonnull QuestThemes themes) {
        QuestHudSettings settings = new QuestHudSettings(new QuestHudDefaults(), services.getQuestPlayerStateService());
        themes.registerHudDisplay(new ClassicHudDisplay(tracks, settings));

        plugin.getEntityStoreRegistry().registerSystem(new QuestHudTickingSystem(services.getQuestProgressionService(), themes));
        plugin.getCommandRegistry().registerCommand(new HudCommand(settings));

        plugin.getEventRegistry().register(SettingsChangedEvent.class, QuestSettings.NAMESPACE, event -> redraw(event, services));
        plugin.getEventRegistry().register(SettingsChangedEvent.class, OpenSettings.KEY_HINTS.namespace(), event -> markReached(event, services));
        plugin.getEventRegistry().registerGlobal(PlayerConnectEvent.class, QuestHudRefresh::handlePlayerConnect);
        plugin.getEventRegistry().registerGlobal(QuestLoadedEvent.class, QuestHudRefresh::handleQuestLoaded);
        plugin.getEventRegistry().registerGlobal(QuestUnloadedEvent.class, QuestHudRefresh::handleQuestUnloaded);
        plugin.getEventRegistry().registerGlobal(QuestUpdatedEvent.class, QuestHudRefresh::handleQuestUpdated);
        plugin.getEventRegistry().registerGlobal(QuestStateChangedEvent.class, QuestHudRefresh::handleQuestStateChanged);
        plugin.getEventRegistry().registerGlobal(QuestTrackedEvent.class, QuestHudRefresh::handleQuestTracked);
        plugin.getEventRegistry().registerGlobal(QuestUntrackedEvent.class, QuestHudRefresh::handleQuestUntracked);
        plugin.getEventRegistry().registerGlobal(QuestAddedToPlayerStoreEvent.class, QuestHudRefresh::handleQuestAddedToPlayerStore);
        plugin.getEventRegistry().registerGlobal(QuestRemovedFromPlayerStoreEvent.class, QuestHudRefresh::handleQuestRemovedFromPlayerStore);
    }

    /**
     * Redraws the trackers a HUD or theme change reaches.
     */
    private static void redraw(@Nonnull SettingsChangedEvent event, @Nonnull OpenQuestsServices services) {
        boolean drawn = event.getChanged().stream().anyMatch(setting -> QuestSettings.HUD.contains(setting) || setting.equals(QuestSettings.HUD_THEME));
        if (drawn) markReached(event, services);
    }

    /**
     * Marks one player's tracker, or everyone's for a server change.
     */
    private static void markReached(@Nonnull SettingsChangedEvent event, @Nonnull OpenQuestsServices services) {
        if (event.getPlayer() != null) QuestHudRefresh.mark(event.getPlayer());
        else services.getPlatform().players().online().forEach(QuestHudRefresh::mark);
    }
}
