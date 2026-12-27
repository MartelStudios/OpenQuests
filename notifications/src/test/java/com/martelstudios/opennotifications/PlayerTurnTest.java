package com.martelstudios.opennotifications;

import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.opennotifications.api.Announcement;
import com.martelstudios.opennotifications.queue.AnnouncementQueue;
import com.martelstudios.opennotifications.queue.FakeScheduler;
import com.martelstudios.opennotifications.queue.Slot;
import com.martelstudios.opennotifications.queue.Ticket;
import com.martelstudios.opennotifications.queue.Turn;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Turns in a real queue, with a world thread that runs only when told to. */
class PlayerTurnTest {

    private final PlayerRef player = TestPlayers.player(UUID.randomUUID());
    private final OwnPackets ownPackets = new OwnPackets();
    private final FakeScheduler scheduler = new FakeScheduler();
    private final AnnouncementQueue queue = new AnnouncementQueue(scheduler);
    private final Deque<Runnable> worldTasks = new ArrayDeque<>();
    private final List<String> log = new ArrayList<>();
    private final List<Throwable> errors = new ArrayList<>();
    private boolean inWorld = true;
    private Runnable hide = () -> log.add("hide own=" + ownPackets.isSending());

    @Test
    void showsOnTheWorldThreadWithItsPacketsMarkedAsOwn() {
        queue.submit(turn(1000, () -> log.add("show own=" + ownPackets.isSending())), 0);
        assertEquals(List.of(), log);

        runWorld();

        assertEquals(List.of("show own=true"), log);
        assertFalse(ownPackets.isSending());
    }

    @Test
    void aTurnLastsFromTheMomentItIsShown() {
        queue.submit(turn(1000, () -> log.add("show")), 0);
        submitNative();
        scheduler.advance(900);
        runWorld();

        scheduler.advance(999);
        assertEquals(List.of("show"), log);
        scheduler.advance(1);
        assertEquals(List.of("show", "native"), log);
    }

    @Test
    void whatIsCancelledIsHiddenBeforeTheNextIsShown() {
        Ticket ticket = queue.submit(turn(1000, () -> log.add("show")), 0);
        runWorld();
        submitNative();

        ticket.cancel();
        ticket.cancel();
        assertTrue(ticket.isDone());
        assertEquals(List.of("show"), log);
        runWorld();

        assertEquals(List.of("show", "hide own=true", "native"), log);
    }

    @Test
    void aWorldTooSlowToHideDoesNotHideTheNext() {
        Ticket ticket = queue.submit(turn(1000, () -> log.add("show")), 0);
        runWorld();
        submitNative();

        ticket.cancel();
        scheduler.advance(1000);
        runWorld();

        assertEquals(List.of("show", "native"), log);
    }

    @Test
    void neverShowsWhatIsCancelledBeforeTheWorldGotToIt() {
        Ticket ticket = queue.submit(turn(1000, () -> log.add("show")), 0);
        submitNative();
        ticket.cancel();
        runWorld();

        assertEquals(List.of("native"), log);
    }

    @Test
    void aWorldStuckForLongShowsTheAnnouncementOnceOnly() {
        queue.submit(turn(1000, () -> log.add("show")), 0);
        scheduler.advance(5000);
        runWorld();

        assertEquals(List.of("show"), log);
    }

    @Test
    void aShowThatThrowsGivesTheScreenBackAndIsReported() {
        IllegalStateException broken = new IllegalStateException("broken");
        queue.submit(turn(1000, () -> {
            throw broken;
        }), 0);
        submitNative();
        runWorld();

        assertEquals(List.of("native"), log);
        assertEquals(List.of(broken), errors);
        assertFalse(ownPackets.isSending());
    }

    @Test
    void aPlayerBetweenTwoWorldsIsToldOnceTheyArrive() {
        inWorld = false;
        Ticket ticket = queue.submit(turn(1000, () -> log.add("show")), 0);
        submitNative();
        scheduler.advance(3000);
        assertFalse(ticket.isDone());

        inWorld = true;
        scheduler.advance(250);
        runWorld();
        scheduler.advance(1000);

        assertEquals(List.of("show", "native"), log);
    }

    @Test
    void aPlayerWhoNeverArrivesIsNotWaitedForLongerThanAnyOther() {
        inWorld = false;
        Ticket ticket = queue.submit(turn(1000, () -> log.add("show")), 0);

        scheduler.advance(16_000);

        assertTrue(ticket.isDone());
        assertEquals(List.of(), log);
    }

    @Test
    void whatIsCancelledBetweenTwoWorldsIsHiddenOnArrival() {
        Ticket ticket = queue.submit(turn(5000, () -> log.add("show")), 0);
        runWorld();
        submitNative();
        inWorld = false;

        ticket.cancel();
        scheduler.advance(300);
        assertTrue(ticket.isDone());
        assertEquals(List.of("show"), log);

        inWorld = true;
        scheduler.advance(250);
        runWorld();

        assertEquals(List.of("show", "hide own=true", "native"), log);
    }

    @Test
    void whatIsCancelledForAPlayerWhoDoesNotArriveFreesTheScreenAtItsEnd() {
        Ticket ticket = queue.submit(turn(1000, () -> log.add("show")), 0);
        runWorld();
        submitNative();
        inWorld = false;

        ticket.cancel();
        scheduler.advance(999);
        assertEquals(List.of("show"), log);
        scheduler.advance(1);

        assertEquals(List.of("show", "native"), log);
    }

    @Test
    void aLateSecondTryDoesNotShowAgainWhatWasCancelled() {
        Ticket ticket = queue.submit(turn(1000, () -> log.add("show")), 0);
        scheduler.advance(2250);
        assertEquals(2, worldTasks.size());
        submitNative();

        worldTasks.poll().run();
        ticket.cancel();
        runWorld();

        assertEquals(List.of("show", "hide own=true", "native"), log);
    }

    @Test
    void aHideThatThrowsAnythingGivesTheScreenBackAndIsReported() {
        IOException undeclared = new IOException("undeclared");
        hide = () -> PlayerTurnTest.<RuntimeException>sneak(undeclared);
        Ticket ticket = queue.submit(turn(1000, () -> log.add("show")), 0);
        runWorld();
        submitNative();

        ticket.cancel();
        runWorld();

        assertEquals(List.of("show", "native"), log);
        assertEquals(List.of(undeclared), errors);
    }

    @Test
    void aHideThatFailsBadlyStillGivesTheScreenBack() {
        hide = () -> {
            throw new AssertionError("bad");
        };
        Ticket ticket = queue.submit(turn(1000, () -> log.add("show")), 0);
        runWorld();
        submitNative();

        ticket.cancel();
        assertThrows(AssertionError.class, this::runWorld);

        assertEquals(List.of("show", "native"), log);
    }

    @Test
    void theEndOfATurnWaitsForAHideUnderWay() {
        hide = () -> {
            scheduler.advance(2000);
            log.add("hidden");
        };
        Ticket ticket = queue.submit(turn(1000, () -> log.add("show")), 0);
        runWorld();
        submitNative();

        ticket.cancel();
        runWorld();

        assertEquals(List.of("show", "hidden", "native"), log);
    }

    @Test
    void refusesADurationOutOfBounds() {
        assertThrows(IllegalArgumentException.class, () -> turn(0, () -> {}));
        assertThrows(IllegalArgumentException.class, () -> turn(-1, () -> {}));
        assertThrows(IllegalArgumentException.class, () -> turn(30_001, () -> {}));
        assertEquals(30_000, turn(30_000, () -> {}).durationMillis());
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> void sneak(Throwable error) throws T {
        throw (T) error;
    }

    private PlayerTurn turn(long durationMillis, Runnable show) {
        Announcement announcement = new Announcement() {
            @Override
            public long durationMillis() {
                return durationMillis;
            }

            @Override
            public void show(PlayerRef shownTo) {
                show.run();
            }

            @Override
            public void hide(PlayerRef shownTo) {
                hide.run();
            }
        };
        return new PlayerTurn(announcement, player, (reached, task, absent) -> {
            if (inWorld) worldTasks.add(task);
            else absent.run();
        }, ownPackets, errors::add);
    }

    /** A turn drawn at once, as the held native titles are. */
    private void submitNative() {
        queue.submit(new Turn() {
            @Override
            public long durationMillis() {
                return 1000;
            }

            @Override
            public void start(Slot slot) {
                if (slot.claim()) log.add("native");
            }

            @Override
            public void stop(Slot slot) {
                slot.release();
            }
        }, 0);
    }

    private void runWorld() {
        while (!worldTasks.isEmpty()) worldTasks.poll().run();
    }
}
