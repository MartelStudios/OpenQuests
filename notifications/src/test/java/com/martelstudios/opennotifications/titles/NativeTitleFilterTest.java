package com.martelstudios.opennotifications.titles;

import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.SoundCategory;
import com.hypixel.hytale.protocol.packets.interface_.EventTitleStyle;
import com.hypixel.hytale.protocol.packets.interface_.HideEventTitle;
import com.hypixel.hytale.protocol.packets.interface_.ShowEventTitle;
import com.hypixel.hytale.protocol.packets.world.PlaySoundEvent2D;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.opennotifications.OwnPackets;
import com.martelstudios.opennotifications.TestPlayers;
import com.martelstudios.opennotifications.queue.AnnouncementQueue;
import com.martelstudios.opennotifications.queue.FakeScheduler;
import com.martelstudios.opennotifications.queue.Slot;
import com.martelstudios.opennotifications.queue.Turn;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NativeTitleFilterTest {

    private record Sent(long at, PlayerRef player, Packet packet) {}

    private final FakeScheduler scheduler = new FakeScheduler();
    private final OwnPackets ownPackets = new OwnPackets();
    private final Map<UUID, AnnouncementQueue> queues = new HashMap<>();
    private final List<Sent> sent = new ArrayList<>();
    private final PlayerRef player = TestPlayers.player(UUID.randomUUID());
    private String mod = "A";
    private final NativeTitleFilter filter = new NativeTitleFilter(this::queue, scheduler, ownPackets, () -> mod, (to, packet) -> {
        assertTrue(ownPackets.isSending());
        assertFalse(this.filter.test(to, packet));
        sent.add(new Sent(scheduler.now(), to, packet));
    });

    @Test
    void aTitleOnAFreeScreenGoesThroughWithItsSound() {
        assertFalse(filter.test(player, title(4)));
        assertFalse(filter.test(player, sound(1)));
    }

    @Test
    void aSecondTitleIsReplayedWithItsSoundOnceTheFirstFadedOut() {
        ShowEventTitle second = title(4);
        PlaySoundEvent2D fanfare = sound(2);

        filter.test(player, title(4));
        filter.test(player, sound(1));
        assertTrue(filter.test(player, second));
        assertTrue(filter.test(player, fanfare));

        scheduler.advance(6999);
        assertEquals(List.of(), sent);
        scheduler.advance(1);
        assertEquals(List.of(new Sent(7000, player, second), new Sent(7000, player, fanfare)), sent);
    }

    @Test
    void onlyTheFirstSoundFollowsAHeldTitle() {
        filter.test(player, title(4));
        filter.test(player, title(4));

        assertTrue(filter.test(player, sound(1)));
        assertFalse(filter.test(player, sound(2)));
    }

    @Test
    void aLaterSoundIsNotHeld() {
        filter.test(player, title(4));
        filter.test(player, title(4));
        scheduler.advance(51);

        assertFalse(filter.test(player, sound(1)));
    }

    @Test
    void aSoundFromAnotherThreadIsNotHeld() throws InterruptedException {
        filter.test(player, title(4));
        filter.test(player, title(4));

        boolean[] held = new boolean[1];
        Thread other = new Thread(() -> held[0] = filter.test(player, sound(1)));
        other.start();
        other.join();

        assertFalse(held[0]);
        assertTrue(filter.test(player, sound(2)));
    }

    @Test
    void anotherPlayerIsNotConcerned() {
        PlayerRef other = TestPlayers.player(UUID.randomUUID());
        filter.test(player, title(4));
        filter.test(player, title(4));

        assertFalse(filter.test(other, sound(1)));
        assertFalse(filter.test(other, title(4)));
    }

    @Test
    void whatATurnSendsIsLeftAlone() {
        filter.test(player, title(4));

        ownPackets.send(() -> {
            assertFalse(filter.test(player, title(4)));
            assertFalse(filter.test(player, sound(1)));
            assertFalse(filter.test(player, new HideEventTitle(0)));
        });
        scheduler.advance(20_000);
        assertEquals(List.of(), sent);
    }

    @Test
    void aTitleGivenUpTakesItsSoundWithIt() {
        queue(player.getUuid()).occupy(16_000);
        filter.test(player, title(4));
        filter.test(player, sound(1));

        scheduler.advance(60_000);

        assertEquals(List.of(), sent);
    }

    @Test
    void hidingATitleStillWaitingDropsIt() {
        filter.test(player, title(4));
        filter.test(player, title(4));

        assertTrue(filter.test(player, new HideEventTitle(1)));
        scheduler.advance(60_000);

        assertEquals(List.of(), sent);
    }

    @Test
    void hidingTheTitleOnScreenFreesItOnceFadedOut() {
        filter.test(player, title(20));
        assertFalse(filter.test(player, new HideEventTitle(1)));

        ShowEventTitle next = title(4);
        assertTrue(filter.test(player, next));
        scheduler.advance(60_000);

        assertEquals(List.of(new Sent(1000, player, next)), sent);
    }

    @Test
    void hidingTwiceDropsTheWaitingTitleThenEndsTheOneOnScreen() {
        filter.test(player, title(20));
        filter.test(player, title(4));

        assertTrue(filter.test(player, new HideEventTitle(1)));
        assertFalse(filter.test(player, new HideEventTitle(1)));
        ShowEventTitle next = title(4);
        filter.test(player, next);
        scheduler.advance(60_000);

        assertEquals(List.of(new Sent(1000, player, next)), sent);
    }

    @Test
    void anEndlessTitleDoesNotHoldTheScreenForever() {
        filter.test(player, title(Float.POSITIVE_INFINITY));
        scheduler.advance(20_000);
        ShowEventTitle next = title(4);
        filter.test(player, next);
        scheduler.advance(60_000);

        assertEquals(List.of(new Sent(30_000, player, next)), sent);
    }

    @Test
    void aTitleOfNoLengthGoesThroughWithoutTakingTheScreen() {
        filter.test(player, title(4));
        assertFalse(filter.test(player, new ShowEventTitle(0, 0, 0, null, EventTitleStyle.Major, null, null)));
    }

    @Test
    void aTitleWaitsForTheAnnouncementOfAMod() {
        queue(player.getUuid()).submit(new Turn() {
            @Override
            public long durationMillis() {
                return 1000;
            }

            @Override
            public void start(Slot slot) {
                slot.claim();
            }

            @Override
            public void stop(Slot slot) {}
        }, 50);
        ShowEventTitle title = title(4);

        assertTrue(filter.test(player, title));
        scheduler.advance(60_000);

        assertEquals(List.of(new Sent(1050, player, title)), sent);
    }

    @Test
    void hidingLeavesTheWaitingTitleOfAnotherMod() {
        ShowEventTitle waiting = title(4);
        filter.test(player, title(4));
        from("B", () -> filter.test(player, waiting));

        assertFalse(filter.test(player, new HideEventTitle(1)));
        scheduler.advance(60_000);

        assertEquals(List.of(new Sent(1000, player, waiting)), sent);
    }

    @Test
    void hidingDropsOnesOwnWaitingTitleEvenBehindAnother() {
        ShowEventTitle others = title(5);
        filter.test(player, title(4));
        from("B", () -> filter.test(player, title(4)));
        from("C", () -> filter.test(player, others));

        from("B", () -> assertTrue(filter.test(player, new HideEventTitle(1))));
        scheduler.advance(60_000);

        assertEquals(List.of(new Sent(7000, player, others)), sent);
    }

    @Test
    void hidingDoesNotWipeTheTitleOfAnotherMod() {
        ShowEventTitle next = title(4);
        filter.test(player, title(4));

        from("B", () -> assertTrue(filter.test(player, new HideEventTitle(1))));
        filter.test(player, next);
        scheduler.advance(60_000);

        assertEquals(List.of(new Sent(7000, player, next)), sent);
    }

    @Test
    void aReplayedTitleStillBelongsToItsMod() {
        filter.test(player, title(4));
        from("B", () -> filter.test(player, title(4)));
        scheduler.advance(7000);

        assertTrue(filter.test(player, new HideEventTitle(1)));
        from("B", () -> assertFalse(filter.test(player, new HideEventTitle(1))));
    }

    @Test
    void aTitleOfTheGameCanBeHiddenByAnyMod() {
        from(null, () -> filter.test(player, title(4)));

        assertFalse(filter.test(player, new HideEventTitle(1)));
    }

    @Test
    void hidingDoesNotWipeTheTitleOfAnAnnouncement() {
        ownPackets.send(() -> filter.test(player, title(4)));
        assertTrue(filter.test(player, new HideEventTitle(1)));
    }

    @Test
    void anEndlessTitleCanStillBeHiddenAfterItsTurn() {
        filter.test(player, title(Float.POSITIVE_INFINITY));
        scheduler.advance(40_000);

        from("B", () -> assertTrue(filter.test(player, new HideEventTitle(1))));
        assertFalse(filter.test(player, new HideEventTitle(1)));
    }

    @Test
    void aTitleThatFadedOutProtectsNothing() {
        filter.test(player, title(4));
        scheduler.advance(7000);

        from("B", () -> assertFalse(filter.test(player, new HideEventTitle(1))));
    }

    @Test
    void aTitleGivenUpDoesNotSwallowTheHide() {
        filter.test(player, title(Float.POSITIVE_INFINITY));
        filter.test(player, title(4));
        scheduler.advance(20_000);

        assertFalse(filter.test(player, new HideEventTitle(1)));
    }

    private void from(String sender, Runnable action) {
        String before = mod;
        mod = sender;
        action.run();
        mod = before;
    }

    private AnnouncementQueue queue(UUID id) {
        return queues.computeIfAbsent(id, key -> new AnnouncementQueue(scheduler));
    }

    private static ShowEventTitle title(float seconds) {
        return new ShowEventTitle(1.5f, 1.5f, seconds, null, EventTitleStyle.Major, null, null);
    }

    private static PlaySoundEvent2D sound(int index) {
        return new PlaySoundEvent2D(index, SoundCategory.UI, 1, 1);
    }
}
