package com.martelstudios.openquests.extension.feedback;

import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.opennotifications.api.OpenNotifications;
import com.martelstudios.opennotifications.queue.AnnouncementQueue;
import com.martelstudios.opennotifications.queue.Scheduler;
import com.martelstudios.opennotifications.queue.Slot;
import com.martelstudios.opennotifications.queue.Turn;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Outcomes going through a real OpenNotifications queue. */
class QueuedOutcomeStageTest {

    private static final UUID GROUP = UUID.randomUUID();
    private static final UUID FIRST = UUID.randomUUID();
    private static final UUID LAST = UUID.randomUUID();

    private final PlayerRef player = TestPlayerRefs.create();
    private final List<String> log = new ArrayList<>();
    private final FakeScheduler scheduler = new FakeScheduler();
    private final AnnouncementQueue queue = new AnnouncementQueue(scheduler);
    private final OpenNotifications notifications = new OpenNotifications(id -> player, id -> queue, (announcement, shownTo) -> new Turn() {
        @Override
        public long durationMillis() {
            return announcement.durationMillis();
        }

        @Override
        public void start(Slot slot) {
            slot.claim();
            announcement.show(shownTo);
        }

        @Override
        public void stop(Slot slot) {
            announcement.hide(shownTo);
            slot.release();
        }
    });
    private final QueuedOutcomeStage queued = new QueuedOutcomeStage(() -> notifications);
    private final GroupOutcomeStage stage = new GroupOutcomeStage(queued, id -> id.equals(GROUP) ? List.of() : List.of(GROUP));

    @Test
    void outcomesPlayOneAfterTheOther() {
        Submission first = submit(FIRST, "first", 1000);
        submit(LAST, "last", 1000);

        scheduler.advance(500);
        assertEquals(List.of("show first", "sound first"), log);
        assertFalse(first.isDone());

        scheduler.advance(1000);
        assertTrue(first.isDone());
        assertEquals(List.of("show first", "sound first", "show last", "sound last"), log);
    }

    @Test
    void theStepThatCompletesAGroupIsNeitherSeenNorHeard() {
        submit(LAST, "last", 1000);
        submit(GROUP, "group", 1000);

        scheduler.advance(10_000);

        assertEquals(List.of("show group", "sound group"), log);
    }

    @Test
    void aStepOnScreenMakesWayForItsGroup() {
        submit(FIRST, "first", 5000);
        scheduler.advance(1000);
        submit(LAST, "last", 5000);
        submit(GROUP, "group", 5000);

        scheduler.advance(100);

        assertEquals(List.of("show first", "sound first", "hide first", "show group", "sound group"), log);
    }

    @Test
    void aStepAlreadyWaitingDoesNotFlashWhenItsGroupEnds() {
        submit(FIRST, "first", 5000);
        submit(LAST, "last", 5000);
        scheduler.advance(1000);
        submit(GROUP, "group", 5000);
        scheduler.advance(100);

        assertEquals(List.of("show first", "sound first", "hide first", "show group", "sound group"), log);
    }

    @Test
    void aThemeCannotOverstayItsTurn() {
        submit(FIRST, "endless", Long.MAX_VALUE);
        submit(LAST, "instant", 0);

        scheduler.advance(31_000);

        assertEquals(List.of("show endless", "sound endless"), log);
        assertEquals(1, queueIsFree());
    }

    private int queueIsFree() {
        return queue.occupy(1) == null ? 0 : 1;
    }

    private Submission submit(UUID questId, String name, long durationMillis) {
        return stage.submit(TestOutcomes.outcome(player, questId, name, durationMillis, log));
    }

    private static final class FakeScheduler implements Scheduler {
        private record Task(Runnable action, long at) {}

        private final List<Task> tasks = new ArrayList<>();
        private long now;

        @Override
        public long now() {
            return now;
        }

        @Override
        public void schedule(Runnable task, long delayMillis) {
            tasks.add(new Task(task, now + delayMillis));
        }

        void advance(long millis) {
            long end = now + millis;
            while (true) {
                Task due = tasks.stream().filter(task -> task.at() <= end).min(Comparator.comparingLong(Task::at)).orElse(null);
                if (due == null) break;
                tasks.remove(due);
                now = due.at();
                due.action().run();
            }
            now = end;
        }
    }
}
