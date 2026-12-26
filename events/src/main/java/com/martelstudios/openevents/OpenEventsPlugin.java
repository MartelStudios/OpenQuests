package com.martelstudios.openevents;

import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.io.adapter.PacketAdapters;
import com.hypixel.hytale.server.core.io.adapter.PacketFilter;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.universe.Universe;
import com.martelstudios.openevents.api.OpenEvents;
import com.martelstudios.openevents.queue.Scheduler;
import com.martelstudios.openevents.titles.NativeTitleFilter;

import javax.annotation.Nonnull;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Entry point of OpenEvents: gives every player a queue, fed by the API and by the native titles.
 */
public class OpenEventsPlugin extends JavaPlugin {

    private PacketFilter registered;

    public OpenEventsPlugin(@Nonnull JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        Scheduler scheduler = new TaskScheduler(getTaskRegistry());
        PlayerQueues queues = new PlayerQueues(scheduler);
        OwnPackets ownPackets = new OwnPackets();
        PlayerThread thread = new WorldPlayerThread();

        OpenEvents.install(new OpenEvents(id -> Universe.get().getPlayer(id), queues::of,
                                          (announcement, player) -> new PlayerTurn(announcement, player, thread, ownPackets, this::report)));

        NativeTitleFilter titles = new NativeTitleFilter(queues::of, scheduler, ownPackets,
                                                         (player, packet) -> player.getPacketHandler().writeNoCache(packet));
        registered = PacketAdapters.registerOutbound(titles);

        getEventRegistry().registerGlobal(PlayerDisconnectEvent.class, event -> {
            UUID player = event.getPlayerRef().getUuid();
            queues.forget(player);
            titles.forget(player);
        });
    }

    @Override
    protected void shutdown() {
        if (registered != null) PacketAdapters.deregisterOutbound(registered);
        OpenEvents.install(null);
    }

    private void report(@Nonnull Throwable error) {
        getLogger().at(Level.SEVERE).withCause(error).log("An announcement failed, the next one takes its turn");
    }
}
