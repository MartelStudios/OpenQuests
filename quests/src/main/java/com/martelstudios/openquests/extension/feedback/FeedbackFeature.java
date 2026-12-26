package com.martelstudios.openquests.extension.feedback;

import com.hypixel.hytale.event.EventPriority;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.common.plugin.PluginIdentifier;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.PluginBase;
import com.hypixel.hytale.server.core.plugin.PluginManager;
import com.hypixel.hytale.server.core.plugin.PluginState;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.core.events.QuestCompletedEvent;
import com.martelstudios.openquests.core.events.QuestPlayerAbandonedEvent;
import com.martelstudios.openquests.extension.themes.QuestThemes;

import javax.annotation.Nonnull;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * The sound and the banner a quest ends on. A presentation choice rather than part of
 * the quest system, so a server wanting its own feedback simply leaves this one out.
 */
public final class FeedbackFeature {

    private static final PluginIdentifier OPEN_NOTIFICATIONS = new PluginIdentifier("MartelStudios", "OpenNotifications");

    private FeedbackFeature() {}

    public static void register(@Nonnull JavaPlugin plugin, @Nonnull OpenQuestsServices services, @Nonnull QuestThemes themes) {
        var stage = new QuestBannerStage(new HudBannerScreen(), (task, delayMillis) -> {
            ScheduledFuture<?> future = plugin.getTaskRegistry().schedule(task, delayMillis, TimeUnit.MILLISECONDS);
            return () -> future.cancel(false);
        });
        var service = new QuestFeedbackService(themes, stage, outcomeStage(plugin, services));

        plugin.getEventRegistry().registerGlobal(PlayerDisconnectEvent.class, event -> stage.forget(event.getPlayerRef().getUuid()));

        // EventPriority.FIRST, so the quest is announced before anything it ends takes the stage:
        // a chain grants its next step on completion, and that step's own arrival can wait.
        plugin.getEventRegistry()
              .registerGlobal(EventPriority.FIRST, QuestCompletedEvent.class, service::handleQuestCompleted);
        plugin.getEventRegistry()
              .registerGlobal(EventPriority.FIRST, QuestPlayerAbandonedEvent.class, service::handleQuestPlayerAbandoned);
    }

    /**
     * Outcomes queue with what other mods announce when OpenNotifications is there, and play at once when it is not.
     */
    @Nonnull
    private static OutcomeStage outcomeStage(@Nonnull JavaPlugin plugin, @Nonnull OpenQuestsServices services) {
        PluginBase openNotifications = PluginManager.get().getPlugin(OPEN_NOTIFICATIONS);
        OutcomeStage direct = new DirectOutcomeStage();
        if (openNotifications == null) return direct;

        QuestGroups groups = new QuestGroups(services.getQuestProgressionService()::getQuest);
        // An admin can unload OpenNotifications without OpenQuests, which only depends on it optionally
        OutcomeStage queued = new OptionalOutcomeStage(() -> openNotifications.getState() == PluginState.ENABLED, new QueuedOutcomeStage(), direct);
        GroupOutcomeStage stage = new GroupOutcomeStage(queued, groups::of);
        plugin.getEventRegistry().registerGlobal(PlayerDisconnectEvent.class, event -> stage.forget(event.getPlayerRef().getUuid()));
        return stage;
    }
}
