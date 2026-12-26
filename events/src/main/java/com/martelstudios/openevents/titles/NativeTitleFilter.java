package com.martelstudios.openevents.titles;

import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.ToClientPacket;
import com.hypixel.hytale.protocol.packets.interface_.HideEventTitle;
import com.hypixel.hytale.protocol.packets.interface_.ShowEventTitle;
import com.hypixel.hytale.protocol.packets.world.PlaySoundEvent2D;
import com.hypixel.hytale.server.core.io.adapter.PlayerPacketFilter;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.openevents.OwnPackets;
import com.martelstudios.openevents.api.Announcement;
import com.martelstudios.openevents.queue.AnnouncementQueue;
import com.martelstudios.openevents.queue.Scheduler;
import com.martelstudios.openevents.queue.Ticket;

import javax.annotation.Nonnull;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Puts the native titles in the queue, whoever sends them: a title arriving while the screen is taken
 * is held back with its sound, then sent again when its turn comes.
 */
public final class NativeTitleFilter implements PlayerPacketFilter {

    /** The titles sent to a player that are not over, oldest first, and the sound expected behind the last. */
    private static final class PlayerTitles {
        private final TitleSoundPairing pairing = new TitleSoundPairing();
        private final Deque<Ticket> tickets = new ArrayDeque<>();

        private synchronized void add(@Nonnull Ticket ticket) {
            tickets.removeIf(Ticket::isDone);
            tickets.add(ticket);
        }

        /** Withdraws the last title still waiting. */
        private synchronized boolean dropLastWaiting() {
            for (Iterator<Ticket> last = tickets.descendingIterator(); last.hasNext(); ) {
                if (last.next().cancelIfWaiting()) {
                    last.remove();
                    return true;
                }
            }
            return false;
        }

        private synchronized void endAfter(long delayMillis) {
            tickets.forEach(ticket -> ticket.endAfter(delayMillis));
        }
    }

    private final Map<UUID, PlayerTitles> titles = new ConcurrentHashMap<>();
    private final Function<UUID, AnnouncementQueue> queues;
    private final Scheduler clock;
    private final OwnPackets ownPackets;
    private final BiConsumer<PlayerRef, ToClientPacket> sender;

    /**
     * @param sender sends a packet to a player
     */
    public NativeTitleFilter(@Nonnull Function<UUID, AnnouncementQueue> queues, @Nonnull Scheduler clock, @Nonnull OwnPackets ownPackets, @Nonnull BiConsumer<PlayerRef, ToClientPacket> sender) {
        this.queues = queues;
        this.clock = clock;
        this.ownPackets = ownPackets;
        this.sender = sender;
    }

    /**
     * @return whether the packet is held back.
     */
    @Override
    public boolean test(PlayerRef player, Packet packet) {
        return switch (packet) {
            case ShowEventTitle title when !ownPackets.isSending() -> show(player, title);
            case HideEventTitle hide when !ownPackets.isSending() -> hide(player, hide);
            case PlaySoundEvent2D sound when !ownPackets.isSending() -> play(player, sound);
            default -> false;
        };
    }

    /**
     * Drops what is remembered of a player who left.
     */
    public void forget(@Nonnull UUID player) {
        titles.remove(player);
    }

    private boolean show(@Nonnull PlayerRef player, @Nonnull ShowEventTitle title) {
        // A title may be sent for as long as its mod likes and hidden later: it must not block the others
        long duration = Math.min(millis(title.fadeInDuration + title.duration + title.fadeOutDuration), Announcement.MAX_DURATION_MILLIS);
        if (duration <= 0) return false;

        PlayerTitles sent = titles.computeIfAbsent(player.getUuid(), id -> new PlayerTitles());
        AnnouncementQueue queue = queues.apply(player.getUuid());

        Ticket shown = queue.occupy(duration);
        if (shown != null) {
            sent.add(shown);
            sent.pairing.expect(null, clock.now());
            return false;
        }

        HeldTitle held = new HeldTitle(title, duration, packet -> ownPackets.send(() -> sender.accept(player, packet)));
        sent.pairing.expect(held, clock.now());
        sent.add(queue.submit(held, 0));
        return true;
    }

    private boolean hide(@Nonnull PlayerRef player, @Nonnull HideEventTitle hide) {
        PlayerTitles sent = titles.get(player.getUuid());
        if (sent == null) return false;
        if (sent.dropLastWaiting()) return true;

        sent.endAfter(Math.max(0, millis(hide.fadeOutDuration)));
        return false;
    }

    private boolean play(@Nonnull PlayerRef player, @Nonnull PlaySoundEvent2D sound) {
        PlayerTitles sent = titles.get(player.getUuid());
        return sent != null && sent.pairing.claim(sound, clock.now());
    }

    private static long millis(float seconds) {
        return (long) (seconds * 1000.0);
    }
}
