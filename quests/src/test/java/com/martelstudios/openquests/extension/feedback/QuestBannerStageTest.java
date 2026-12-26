package com.martelstudios.openquests.extension.feedback;

import com.hypixel.hytale.server.core.Message;
import com.martelstudios.openquests.extension.feedback.QuestBannerTimeline.Step;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestBannerStageTest {

    private static final QuestBannerLook LOOK = new QuestBannerLook("in.ui", "out.ui", 4, 300, 3000, 600);
    private static final UUID PLAYER = UUID.randomUUID();

    private final FakeScheduler scheduler = new FakeScheduler();
    private final RecordingScreen screen = new RecordingScreen();
    private final QuestBannerStage stage = new QuestBannerStage(screen, scheduler);

    @Test
    void playsEveryStepAtItsTime() {
        stage.play(PLAYER, banner("first"), LOOK);
        scheduler.runUntil(3900);

        assertEquals(8, screen.draws.size());
        assertEquals(1, screen.removals);
    }

    @Test
    void aNewBannerCancelsThePendingSteps() {
        QuestBanner first = banner("first");
        QuestBanner second = banner("second");

        stage.play(PLAYER, first, LOOK);
        scheduler.runUntil(100);
        int drawnBefore = screen.draws.size();
        stage.play(PLAYER, second, LOOK);
        scheduler.runUntil(10_000);

        assertTrue(screen.draws.subList(drawnBefore, screen.draws.size()).stream().allMatch(draw -> draw.banner() == second));
        assertEquals(1, screen.removals);
    }

    @Test
    void forgettingAPlayerDropsTheBanner() {
        stage.play(PLAYER, banner("first"), LOOK);
        stage.forget(PLAYER);
        scheduler.runUntil(10_000);

        assertEquals(1, screen.draws.size());
        assertEquals(0, screen.removals);
    }

    @Test
    void stoppingTakesTheBannerOffTheScreen() {
        stage.play(PLAYER, banner("first"), LOOK);
        scheduler.runUntil(100);
        int drawnBefore = screen.draws.size();

        stage.stop(PLAYER);
        stage.stop(PLAYER);
        scheduler.runUntil(10_000);

        assertEquals(drawnBefore, screen.draws.size());
        assertEquals(1, screen.removals);
        assertTrue(screen.removalGuards.getLast().getAsBoolean());
    }

    @Test
    void zeroDelayStepsStillDrawInOrder() {
        RecordingScreen immediate = new RecordingScreen();
        QuestBannerStage now = new QuestBannerStage(immediate, (task, delay) -> {
            if (delay == 0) task.run();
            return () -> {};
        });

        now.play(PLAYER, banner("first"), new QuestBannerLook("in.ui", "out.ui", 4, 0, 3000, 600));

        assertEquals(List.of(1, 2, 3, 4), immediate.draws.stream().map(draw -> draw.step().textLevel()).toList());
    }

    @Test
    void aReplacedBannerNoLongerPassesItsGuard() {
        stage.play(PLAYER, banner("first"), LOOK);
        BooleanSupplier firstGuard = screen.guards.getLast();
        stage.play(PLAYER, banner("second"), LOOK);

        assertFalse(firstGuard.getAsBoolean());
        assertTrue(screen.guards.getLast().getAsBoolean());
    }

    @Test
    void anOldRemovalDoesNotHideANewerBanner() {
        stage.play(PLAYER, banner("first"), LOOK);
        scheduler.runUntil(3900);
        BooleanSupplier removalGuard = screen.removalGuards.getLast();
        stage.play(PLAYER, banner("second"), LOOK);

        assertFalse(removalGuard.getAsBoolean());
    }

    @Test
    void onlyTheFirstStepOfABannerOpensIt() {
        stage.play(PLAYER, banner("first"), LOOK);
        scheduler.runUntil(100);
        stage.play(PLAYER, banner("second"), LOOK);
        scheduler.runUntil(10_000);

        assertEquals(List.of(true, false, true), screen.openings.subList(0, 3));
        assertEquals(2, screen.openings.stream().filter(opening -> opening).count());
    }

    private static QuestBanner banner(String title) {
        return new QuestBanner(QuestBannerKind.SUCCESSFUL, Message.raw("Quest completed"), Message.raw(title), null);
    }

    private record Draw(QuestBanner banner, Step step) {}

    private static final class RecordingScreen implements QuestBannerScreen {
        final List<Draw> draws = new ArrayList<>();
        final List<BooleanSupplier> guards = new ArrayList<>();
        final List<Boolean> openings = new ArrayList<>();
        final List<BooleanSupplier> removalGuards = new ArrayList<>();
        int removals;

        @Override
        public void draw(UUID player, QuestBanner banner, Step step, int textLevels, boolean opening, BooleanSupplier current) {
            draws.add(new Draw(banner, step));
            openings.add(opening);
            guards.add(current);
        }

        @Override
        public void remove(UUID player, BooleanSupplier current) {
            removals++;
            removalGuards.add(current);
        }
    }

    /** Runs tasks in time order on demand; a cancelled task never runs. */
    private static final class FakeScheduler implements QuestBannerStage.Scheduler {
        private record Pending(Runnable task, long at, boolean[] cancelled) {}

        private final List<Pending> pending = new ArrayList<>();
        private long now;

        @Override
        public Runnable schedule(Runnable task, long delayMillis) {
            boolean[] cancelled = {false};
            pending.add(new Pending(task, now + delayMillis, cancelled));
            return () -> cancelled[0] = true;
        }

        void runUntil(long time) {
            while (true) {
                Pending next = pending.stream().filter(p -> p.at() <= time).min((a, b) -> Long.compare(a.at(), b.at())).orElse(null);
                if (next == null) break;
                pending.remove(next);
                now = Math.max(now, next.at());
                if (!next.cancelled()[0]) next.task().run();
            }
            now = Math.max(now, time);
        }
    }
}
