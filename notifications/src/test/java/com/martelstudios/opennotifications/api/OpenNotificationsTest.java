package com.martelstudios.opennotifications.api;

import com.hypixel.hytale.protocol.packets.interface_.EventTitleStyle;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.opennotifications.TestPlayers;
import com.martelstudios.opennotifications.queue.AnnouncementQueue;
import com.martelstudios.opennotifications.queue.FakeScheduler;
import com.martelstudios.opennotifications.queue.Slot;
import com.martelstudios.opennotifications.queue.Turn;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenNotificationsTest {

    private final PlayerRef online = TestPlayers.player(UUID.randomUUID());
    private final FakeScheduler scheduler = new FakeScheduler();
    private final AnnouncementQueue queue = new AnnouncementQueue(scheduler);
    private final List<Long> shownAt = new ArrayList<>();
    private final Announcement title = Announcement.title(Message.raw("Title"), Message.raw(""), EventTitleStyle.Major, null, 3, 1, 1, null);
    private final OpenNotifications events = new OpenNotifications(id -> id.equals(online.getUuid()) ? online : null, id -> queue, (announcement, player) -> new Turn() {
        @Override
        public long durationMillis() {
            return announcement.durationMillis();
        }

        @Override
        public void start(Slot slot) {
            slot.claim();
            shownAt.add(scheduler.now());
        }

        @Override
        public void stop(Slot slot) {}
    });

    @AfterEach
    void uninstall() {
        OpenNotifications.install(null);
    }

    @Test
    void announcesAfterTheMomentLeftToCancel() {
        AnnouncementHandle handle = events.announce(online.getUuid(), title);
        scheduler.advance(49);
        assertEquals(List.of(), shownAt);

        scheduler.advance(5000);
        assertEquals(List.of(50L), shownAt);
        assertFalse(handle.isDone());
        scheduler.advance(1);
        assertTrue(handle.isDone());
    }

    @Test
    void anOfflinePlayerIsToldNothing() {
        AnnouncementHandle handle = events.announce(UUID.randomUUID(), title);
        handle.cancel();
        scheduler.advance(5000);

        assertTrue(handle.isDone());
        assertEquals(List.of(), shownAt);
    }

    @Test
    void isOnlyThereOnceInstalled() {
        assertThrows(IllegalStateException.class, OpenNotifications::get);
        OpenNotifications.install(events);
        assertSame(events, OpenNotifications.get());
    }
}
