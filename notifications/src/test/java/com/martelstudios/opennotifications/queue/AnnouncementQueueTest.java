package com.martelstudios.opennotifications.queue;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnnouncementQueueTest {

    private final FakeScheduler scheduler = new FakeScheduler();
    private final AnnouncementQueue queue = new AnnouncementQueue(scheduler);
    private final List<String> log = new ArrayList<>();

    @Test
    void showsOneAtATimeInOrder() {
        submit("a", 1000);
        submit("b", 1000);
        submit("c", 1000);

        assertEquals(List.of("0 a"), log);
        scheduler.advance(5000);
        assertEquals(List.of("0 a", "1000 b", "2000 c"), log);
    }

    @Test
    void aTurnShownToItsEndIsDoneAndNotStopped() {
        Ticket ticket = submit("a", 1000);

        scheduler.advance(999);
        assertFalse(ticket.isDone());
        scheduler.advance(1);
        assertTrue(ticket.isDone());
        assertEquals(List.of("0 a"), log);
    }

    @Test
    void aDelayedAnnouncementCancelledAtOnceIsNeverShown() {
        Ticket child = queue.submit(new Recorded("child", 1000), 50);
        child.cancel();
        queue.submit(new Recorded("parent", 1000), 50);

        scheduler.advance(5000);

        assertTrue(child.isDone());
        assertEquals(List.of("50 parent"), log);
    }

    @Test
    void aDelayedAnnouncementKeepsItsPlace() {
        queue.submit(new Recorded("first", 1000), 50);
        queue.submit(new Recorded("second", 1000), 0);

        scheduler.advance(5000);

        assertEquals(List.of("50 first", "1050 second"), log);
    }

    @Test
    void cancellingAWaitingAnnouncementLeavesTheOthers() {
        submit("a", 1000);
        Ticket b = submit("b", 1000);
        submit("c", 1000);

        assertTrue(b.cancelIfWaiting());
        assertFalse(b.cancelIfWaiting());
        scheduler.advance(5000);

        assertTrue(b.isDone());
        assertEquals(List.of("0 a", "1000 c"), log);
    }

    @Test
    void cancellingTheOneOnScreenStopsItAndStartsTheNext() {
        Ticket a = submit("a", 1000);
        submit("b", 1000);
        submit("c", 1000);

        scheduler.advance(300);
        a.cancel();
        scheduler.advance(5000);

        assertTrue(a.isDone());
        assertEquals(List.of("0 a", "300 stop a", "300 b", "1300 c"), log);
    }

    @Test
    void cancellingTwiceOrAfterTheEndDoesNothing() {
        Ticket a = submit("a", 1000);
        scheduler.advance(100);
        a.cancel();
        a.cancel();
        Ticket b = submit("b", 1000);
        scheduler.advance(2000);
        b.cancel();

        assertEquals(List.of("0 a", "100 stop a", "100 b"), log);
    }

    @Test
    void givesUpWhatWaitedMoreThanFifteenSeconds() {
        submit("long", 15_001);
        Ticket late = submit("late", 1000);
        scheduler.advance(10_000);
        submit("recent", 1000);

        scheduler.advance(20_000);

        assertTrue(late.isDone());
        assertEquals(List.of("0 long", "15001 recent"), log);
    }

    @Test
    void whatWaitedTooLongIsOverEvenWhileAnotherIsShowing() {
        submit("long", 30_000);
        Ticket late = submit("late", 1000);

        scheduler.advance(15_000);
        assertFalse(late.isDone());
        scheduler.advance(1);
        assertTrue(late.isDone());
    }

    @Test
    void aTurnThatNeverClaimsTheScreenIsTriedAgainThenGivenUp() {
        List<Long> tries = new ArrayList<>();
        Ticket lost = queue.submit(new Recorded("lost", 1000) {
            @Override
            public void start(Slot slot) {
                tries.add(scheduler.now());
            }
        }, 0);
        submit("next", 1000);

        scheduler.advance(16_000);

        assertEquals(List.of(0L, 2250L, 4500L), tries.subList(0, 3));
        assertTrue(lost.isDone());
        assertTrue(log.isEmpty());
        assertEquals(7, tries.size());
    }

    @Test
    void onlyWhatIsNotOnScreenIsCancelledIfWaiting() {
        Ticket a = submit("a", 1000);

        assertFalse(a.cancelIfWaiting());
        assertFalse(a.isDone());
    }

    @Test
    void stillShowsWhatWaitedExactlyFifteenSeconds() {
        submit("long", 15_000);
        submit("waiting", 1000);

        scheduler.advance(20_000);

        assertEquals(List.of("0 long", "15000 waiting"), log);
    }

    @Test
    void aTurnThatFailsLeavesTheScreenToTheNext() {
        Ticket broken = queue.submit(new Recorded("broken", 1000) {
            @Override
            public void start(Slot slot) {
                slot.claim();
                slot.release();
            }
        }, 0);
        submit("b", 1000);

        assertTrue(broken.isDone());
        assertEquals(List.of("0 b"), log);
    }

    @Test
    void anOldFailureDoesNotEndANewerTurn() {
        List<Slot> failures = new ArrayList<>();
        queue.submit(new Recorded("a", 1000) {
            @Override
            public void start(Slot slot) {
                slot.claim();
                failures.add(slot);
            }
        }, 0);
        scheduler.advance(1000);
        Ticket b = submit("b", 1000);

        failures.getFirst().release();

        assertFalse(b.isDone());
    }

    @Test
    void occupyingAFreeScreenMakesTheNextWait() {
        assertNotNull(queue.occupy(700));
        submit("a", 1000);

        scheduler.advance(5000);

        assertEquals(List.of("700 a"), log);
    }

    @Test
    void aTakenOrPromisedScreenCannotBeOccupied() {
        queue.submit(new Recorded("promised", 1000), 50);
        assertNull(queue.occupy(700));

        scheduler.advance(60);
        assertNull(queue.occupy(700));

        scheduler.advance(1000);
        assertNotNull(queue.occupy(700));
    }

    @Test
    void endingATurnEarlyFreesTheScreenAfterTheDelay() {
        Ticket title = queue.occupy(10_000);
        submit("a", 1000);

        scheduler.advance(1000);
        title.endAfter(500);
        scheduler.advance(20_000);

        assertEquals(List.of("1500 a"), log);
    }

    @Test
    void endingATurnNeverMakesItLonger() {
        Ticket title = queue.occupy(1000);
        submit("a", 1000);

        title.endAfter(9000);
        scheduler.advance(20_000);

        assertEquals(List.of("1000 a"), log);
    }

    @Test
    void clearingForgetsEverythingWithoutTouchingTheScreen() {
        Ticket a = submit("a", 1000);
        Ticket b = submit("b", 1000);

        queue.clear();
        scheduler.advance(5000);

        assertTrue(a.isDone());
        assertTrue(b.isDone());
        assertEquals(List.of("0 a"), log);
    }

    @Test
    void aTurnMaySubmitAnotherWhileStarting() {
        queue.submit(new Recorded("outer", 1000) {
            @Override
            public void start(Slot slot) {
                super.start(slot);
                submit("inner", 1000);
            }
        }, 0);

        scheduler.advance(5000);

        assertEquals(List.of("0 outer", "1000 inner"), log);
    }

    private Ticket submit(String name, long durationMillis) {
        return queue.submit(new Recorded(name, durationMillis), 0);
    }

    private class Recorded implements Turn {
        private final String name;
        private final long durationMillis;

        Recorded(String name, long durationMillis) {
            this.name = name;
            this.durationMillis = durationMillis;
        }

        @Override
        public long durationMillis() {
            return durationMillis;
        }

        @Override
        public void start(Slot slot) {
            slot.claim();
            log.add(scheduler.now() + " " + name);
        }

        @Override
        public void stop(Slot slot) {
            log.add(scheduler.now() + " stop " + name);
            slot.release();
        }
    }
}
