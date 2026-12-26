package com.martelstudios.openevents;

import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.openevents.api.Announcement;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerTurnTest {

    private final PlayerRef player = TestPlayers.player(UUID.randomUUID());
    private final OwnPackets ownPackets = new OwnPackets();
    private final Deque<Runnable> worldTasks = new ArrayDeque<>();
    private final List<String> log = new ArrayList<>();
    private final List<Throwable> errors = new ArrayList<>();
    private boolean inWorld = true;

    @Test
    void showsOnTheWorldThreadWithItsPacketsMarkedAsOwn() {
        turn(1000, () -> log.add("show own=" + ownPackets.isSending())).start(() -> log.add("failed"));
        assertEquals(List.of(), log);

        runWorld();

        assertEquals(List.of("show own=true"), log);
        assertFalse(ownPackets.isSending());
    }

    @Test
    void hidesWhatIsStoppedWhileShowing() {
        PlayerTurn turn = turn(1000, () -> log.add("show"));
        turn.start(() -> {});
        runWorld();

        turn.stop();
        turn.stop();
        runWorld();

        assertEquals(List.of("show", "hide own=true"), log);
    }

    @Test
    void neverShowsWhatIsStoppedBeforeTheWorldGotToIt() {
        PlayerTurn turn = turn(1000, () -> log.add("show"));
        turn.start(() -> {});
        turn.stop();
        runWorld();

        assertEquals(List.of(), log);
    }

    @Test
    void aShowThatThrowsGivesTheScreenBackAndIsReported() {
        IllegalStateException broken = new IllegalStateException("broken");
        PlayerTurn turn = turn(1000, () -> {
            throw broken;
        });
        turn.start(() -> log.add("failed"));
        runWorld();

        assertEquals(List.of("failed"), log);
        assertEquals(List.of(broken), errors);
        assertFalse(ownPackets.isSending());
    }

    @Test
    void aPlayerInNoWorldGivesTheScreenBack() {
        inWorld = false;
        turn(1000, () -> log.add("show")).start(() -> log.add("failed"));

        assertEquals(List.of("failed"), log);
    }

    @Test
    void refusesADurationOutOfBounds() {
        assertThrows(IllegalArgumentException.class, () -> turn(0, () -> {}));
        assertThrows(IllegalArgumentException.class, () -> turn(-1, () -> {}));
        assertThrows(IllegalArgumentException.class, () -> turn(30_001, () -> {}));
        assertEquals(30_000, turn(30_000, () -> {}).durationMillis());
        assertTrue(errors.isEmpty());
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
                log.add("hide own=" + ownPackets.isSending());
            }
        };
        return new PlayerTurn(announcement, player, (reached, task, absent) -> {
            if (inWorld) worldTasks.add(task);
            else absent.run();
        }, ownPackets, errors::add);
    }

    private void runWorld() {
        while (!worldTasks.isEmpty()) worldTasks.poll().run();
    }
}
