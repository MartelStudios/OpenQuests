package com.martelstudios.opennotifications;

import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.io.adapter.PacketAdapters;
import com.hypixel.hytale.server.core.io.adapter.PacketFilter;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.universe.Universe;
import com.martelstudios.opennotifications.api.OpenNotifications;
import com.martelstudios.opennotifications.queue.Scheduler;
import com.martelstudios.opennotifications.titles.CallingMod;
import com.martelstudios.opennotifications.titles.NativeTitleFilter;

import javax.annotation.Nonnull;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

/**
 * Entry point of OpenNotifications: gives every player a queue, fed by the API and by the native titles.
 */
public class OpenNotificationsPlugin extends JavaPlugin {

    /** A player is still found on the server while their departure is announced. */
    private static final long GONE_SECONDS = 5;

    private PacketFilter registered;
    private PlayerQueues queues;

    public OpenNotificationsPlugin(@Nonnull JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        Scheduler scheduler = new TaskScheduler(getTaskRegistry());
        queues = new PlayerQueues(scheduler);
        OwnPackets ownPackets = new OwnPackets();
        PlayerThread thread = new WorldPlayerThread();

        OpenNotifications.install(new OpenNotifications(id -> Universe.get().getPlayer(id), queues::of,
                                          (announcement, player) -> new PlayerTurn(announcement, player, thread, ownPackets, this::report)));

        NativeTitleFilter titles = new NativeTitleFilter(queues::of, scheduler, ownPackets, new CallingMod(),
                                                         (player, packet) -> player.getPacketHandler().writeNoCache(packet));
        registered = PacketAdapters.registerOutbound(titles);

        getEventRegistry().registerGlobal(PlayerDisconnectEvent.class, event -> {
            UUID player = event.getPlayerRef().getUuid();
            Runnable forget = () -> {
                queues.forget(player);
                titles.forget(player);
            };
            forget.run();
            // Again for what was announced to them on the way out
            getTaskRegistry().schedule(() -> {
                if (Universe.get().getPlayer(player) == null) forget.run();
            }, GONE_SECONDS, TimeUnit.SECONDS);
        });
    }

    @Override
    protected void shutdown() {
        if (registered != null) PacketAdapters.deregisterOutbound(registered);
        OpenNotifications.install(null);
        if (queues != null) queues.clear();
    }

    private void report(@Nonnull Throwable error) {
        getLogger().at(Level.SEVERE).withCause(error).log("An announcement failed, the next one takes its turn");
    }
}
