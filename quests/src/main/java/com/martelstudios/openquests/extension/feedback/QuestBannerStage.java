package com.martelstudios.openquests.extension.feedback;

import com.martelstudios.openquests.extension.feedback.QuestBannerTimeline.Step;

import javax.annotation.Nonnull;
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
        volatile Runnable cancel = () -> {};
    }

    private final QuestBannerScreen screen;
    private final Scheduler scheduler;
    private final Map<UUID, Run> current = new ConcurrentHashMap<>();

    /**
     * @param scheduler runs the later steps; one step is pending at a time, so they keep their order
     */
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

        perform(player, run, banner, QuestBannerTimeline.of(look), 0, look.textLevels());
    }

    /**
     * Drops the player's banner without touching their screen, for a player who left.
     */
    public void forget(@Nonnull UUID player) {
        cancel(current.remove(player));
    }

    /**
     * Takes the banner playing for the player off their screen.
     */
    public void stop(@Nonnull UUID player) {
        Run run = current.remove(player);
        if (run == null) return;

        cancel(run);
        screen.remove(player, () -> !current.containsKey(player));
    }

    // Each step schedules the next one, so steps due at the same time still run in order
    private void perform(@Nonnull UUID player, @Nonnull Run run, @Nonnull QuestBanner banner, @Nonnull List<Step> steps, int index, int textLevels) {
        Step step = steps.get(index);
        if (step.isRemoval()) {
            if (current.remove(player, run)) screen.remove(player, () -> !current.containsKey(player));
            return;
        }
        if (current.get(player) != run) return;

        screen.draw(player, banner, step, textLevels, index == 0, () -> current.get(player) == run);

        Step next = steps.get(index + 1);
        run.cancel = scheduler.schedule(() -> perform(player, run, banner, steps, index + 1, textLevels), next.atMillis() - step.atMillis());
    }

    private static void cancel(Run run) {
        if (run != null) run.cancel.run();
    }
}
