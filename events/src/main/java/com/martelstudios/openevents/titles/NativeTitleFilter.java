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
import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Puts the native titles in the queue, whoever sends them: a title arriving while the screen is taken
 * is held back with its sound, then sent again when its turn comes.
 */
public final class NativeTitleFilter implements PlayerPacketFilter {

    /** The sender of the titles shown by an announcement: its mod hides them by cancelling it. */
    private static final String ANNOUNCEMENT = "OpenEvents announcement";

    /**
     * A title in the queue.
     *
     * @param sender the mod that sent it, or {@code null} when it is unknown
     */
    private record QueuedTitle(@Nullable String sender, @Nonnull Ticket ticket) {}

    /** The last title the client was told to show. */
    private record DrawnTitle(@Nonnull ShowEventTitle title, @Nullable String sender, long at) {
        /** The title may outlast its turn, which is capped. */
        private boolean isOver(long now) {
            return now - at >= length(title);
        }
    }

    /** The titles sent to a player that are not over, oldest first, and the sound expected behind the last. */
    private static final class PlayerTitles {
        private final TitleSoundPairing pairing = new TitleSoundPairing();
        private final Deque<QueuedTitle> queued = new ArrayDeque<>();
        @Nullable
        private DrawnTitle drawn;

        private synchronized void add(@Nullable String sender, @Nonnull Ticket ticket) {
            queued.removeIf(title -> title.ticket.isDone());
            queued.add(new QueuedTitle(sender, ticket));
        }

        private synchronized void draw(@Nonnull ShowEventTitle title, @Nullable String sender, long now) {
            drawn = new DrawnTitle(title, sender, now);
        }

        /** Records a title sent during a turn, already known when it is a held one sent again. */
        private synchronized void drawOwn(@Nonnull ShowEventTitle title, long now) {
            if (drawn == null || drawn.title != title) draw(title, ANNOUNCEMENT, now);
        }

        private synchronized void wipe() {
            drawn = null;
        }

        /** An unknown sender on either side gets the benefit of the doubt. */
        private synchronized boolean showsTitleOfAnother(@Nullable String sender, long now) {
            return drawn != null && !drawn.isOver(now) && drawn.sender != null && sender != null && !drawn.sender.equals(sender);
        }

        /** Withdraws the last title of {@code sender} still waiting. */
        private synchronized boolean dropLastWaiting(@Nullable String sender) {
            for (Iterator<QueuedTitle> last = queued.descendingIterator(); last.hasNext(); ) {
                QueuedTitle title = last.next();
                if (Objects.equals(title.sender, sender) && title.ticket.cancelIfWaiting()) {
                    last.remove();
                    return true;
                }
            }
            return false;
        }

        private synchronized void endAfter(long delayMillis) {
            queued.forEach(title -> title.ticket.endAfter(delayMillis));
        }
    }

    private final Map<UUID, PlayerTitles> titles = new ConcurrentHashMap<>();
    private final Function<UUID, AnnouncementQueue> queues;
    private final Scheduler clock;
    private final OwnPackets ownPackets;
    private final Supplier<String> callingMod;
    private final BiConsumer<PlayerRef, ToClientPacket> sender;

    /**
     * @param callingMod names the mod sending the packet under test, or gives {@code null}
     * @param sender     sends a packet to a player
     */
    public NativeTitleFilter(@Nonnull Function<UUID, AnnouncementQueue> queues, @Nonnull Scheduler clock, @Nonnull OwnPackets ownPackets, @Nonnull Supplier<String> callingMod, @Nonnull BiConsumer<PlayerRef, ToClientPacket> sender) {
        this.queues = queues;
        this.clock = clock;
        this.ownPackets = ownPackets;
        this.callingMod = callingMod;
        this.sender = sender;
    }

    /**
     * @return whether the packet is held back.
     */
    @Override
    public boolean test(PlayerRef player, Packet packet) {
        if (ownPackets.isSending()) {
            follow(player, packet);
            return false;
        }
        return switch (packet) {
            case ShowEventTitle title -> show(player, title);
            case HideEventTitle hide -> hide(player, hide);
            case PlaySoundEvent2D sound -> play(player, sound);
            default -> false;
        };
    }

    /**
     * Drops what is remembered of a player who left.
     */
    public void forget(@Nonnull UUID player) {
        titles.remove(player);
    }

    /** Keeps track of what a turn draws, for the mods that hide a title without naming it. */
    private void follow(@Nonnull PlayerRef player, @Nonnull Packet packet) {
        switch (packet) {
            case ShowEventTitle title -> of(player).drawOwn(title, clock.now());
            case HideEventTitle _ -> of(player).wipe();
            default -> {}
        }
    }

    private boolean show(@Nonnull PlayerRef player, @Nonnull ShowEventTitle title) {
        // A title may be sent for as long as its mod likes and hidden later: it must not block the others
        long duration = Math.min(length(title), Announcement.MAX_DURATION_MILLIS);
        if (duration <= 0) return false;

        String mod = callingMod.get();
        PlayerTitles sent = of(player);
        AnnouncementQueue queue = queues.apply(player.getUuid());

        Ticket shown = queue.occupy(duration);
        if (shown != null) {
            sent.add(mod, shown);
            sent.draw(title, mod, clock.now());
            sent.pairing.expect(null, clock.now());
            return false;
        }

        HeldTitle held = new HeldTitle(title, duration, packet -> {
            if (packet == title) sent.draw(title, mod, clock.now());
            ownPackets.send(() -> sender.accept(player, packet));
        });
        sent.pairing.expect(held, clock.now());
        sent.add(mod, queue.submit(held, 0));
        return true;
    }

    private boolean hide(@Nonnull PlayerRef player, @Nonnull HideEventTitle hide) {
        PlayerTitles sent = titles.get(player.getUuid());
        if (sent == null) return false;

        String mod = callingMod.get();
        if (sent.dropLastWaiting(mod) || sent.showsTitleOfAnother(mod, clock.now())) return true;

        sent.wipe();
        sent.endAfter(Math.max(0, millis(hide.fadeOutDuration)));
        return false;
    }

    @Nonnull
    private PlayerTitles of(@Nonnull PlayerRef player) {
        return titles.computeIfAbsent(player.getUuid(), id -> new PlayerTitles());
    }

    private boolean play(@Nonnull PlayerRef player, @Nonnull PlaySoundEvent2D sound) {
        PlayerTitles sent = titles.get(player.getUuid());
        return sent != null && sent.pairing.claim(sound, clock.now());
    }

    private static long length(@Nonnull ShowEventTitle title) {
        return millis(title.fadeInDuration + title.duration + title.fadeOutDuration);
    }

    private static long millis(float seconds) {
        return (long) (seconds * 1000.0);
    }
}
