package com.martelstudios.openquests.extension.feedback;

import com.martelstudios.openquests.extension.feedback.QuestBannerTimeline.Step;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Plays quest banners, one at a time per player: a banner arriving while another plays replaces it.
 */
public final class QuestBannerStage {

    /**
     * Runs a task later.
     */
    @FunctionalInterface
    public interface Scheduler {

        /**
         * @return the action cancelling the task if it has not run yet.
         */
        @Nonnull
        Runnable schedule(@Nonnull Runnable task, long delayMillis);
    }

    /** One banner being played; a step only acts while its run is still the player's current one. */
    private static final class Run {
        final List<Runnable> cancels = new ArrayList<>();
    }

    private final QuestBannerScreen screen;
    private final Scheduler scheduler;
    private final Map<UUID, Run> current = new ConcurrentHashMap<>();

    public QuestBannerStage(@Nonnull QuestBannerScreen screen, @Nonnull Scheduler scheduler) {
        this.screen = screen;
        this.scheduler = scheduler;
    }

    /**
     * Shows that banner to the player at once, replacing any banner still playing for them.
     */
    public void play(@Nonnull UUID player, @Nonnull QuestBanner banner, @Nonnull QuestBannerLook look) {
        Run run = new Run();
        cancel(current.put(player, run));

        List<Step> steps = QuestBannerTimeline.of(look);
        synchronized (run) {
            for (Step step : steps.subList(1, steps.size())) {
                run.cancels.add(scheduler.schedule(() -> perform(player, run, banner, step, look.textLevels()), step.atMillis()));
            }
        }
        perform(player, run, banner, steps.getFirst(), look.textLevels());
    }

    /**
     * Drops the player's banner without touching their screen, for a player who left.
     */
    public void forget(@Nonnull UUID player) {
        cancel(current.remove(player));
    }

    private void perform(@Nonnull UUID player, @Nonnull Run run, @Nonnull QuestBanner banner, @Nonnull Step step, int textLevels) {
        if (step.isRemoval()) {
            if (current.remove(player, run)) screen.remove(player);
            return;
        }
        if (current.get(player) == run) screen.draw(player, banner, step, textLevels);
    }

    private static void cancel(Run run) {
        if (run == null) return;
        synchronized (run) {
            run.cancels.forEach(Runnable::run);
        }
    }
}
