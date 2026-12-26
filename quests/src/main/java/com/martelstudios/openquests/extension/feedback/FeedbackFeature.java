package com.martelstudios.openquests.extension.feedback;

import com.hypixel.hytale.event.EventPriority;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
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
     * Outcomes queue with what other mods announce, and a group speaks for its steps.
     */
    @Nonnull
    private static OutcomeStage outcomeStage(@Nonnull JavaPlugin plugin, @Nonnull OpenQuestsServices services) {
        QuestGroups groups = new QuestGroups(services.getQuestProgressionService()::getQuest);
        GroupOutcomeStage stage = new GroupOutcomeStage(new QueuedOutcomeStage(), groups::of);
        plugin.getEventRegistry().registerGlobal(PlayerDisconnectEvent.class, event -> stage.forget(event.getPlayerRef().getUuid()));
        return stage;
    }
}
