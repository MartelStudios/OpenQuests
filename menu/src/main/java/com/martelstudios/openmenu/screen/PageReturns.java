package com.martelstudios.openmenu.screen;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.protocol.packets.interface_.CustomPage;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageEvent;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageEventType;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.Page;
import com.hypixel.hytale.protocol.packets.interface_.SetPage;
import com.hypixel.hytale.protocol.packets.window.ClientOpenWindow;
import com.hypixel.hytale.protocol.packets.worldmap.TeleportToWorldMapMarker;
import com.hypixel.hytale.protocol.packets.worldmap.TeleportToWorldMapPosition;
import com.hypixel.hytale.protocol.packets.worldmap.UpdateWorldMapVisible;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.CustomUIPage;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.io.adapter.PacketAdapters;
import com.hypixel.hytale.server.core.io.adapter.PacketFilter;
import com.hypixel.hytale.server.core.io.adapter.PlayerPacketWatcher;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** Brings a player back to OpenMenu when they leave the world map, or press Esc on a page without a menu bar, opened from it. */
public final class PageReturns implements AutoCloseable {
    private static final long MAP_LEFT_MILLIS = 100;

    private final ConcurrentHashMap<PlayerRef, Away> active = new ConcurrentHashMap<>();
    // Those whose last page sent by the server is the world map
    private final Set<PlayerRef> onMap = ConcurrentHashMap.newKeySet();
    private Consumer<PlayerRef> back;
    private PacketFilter inbound;
    private PacketFilter outbound;
    private volatile boolean open;

    /** Installs passive observers for the lifetime of the menu plugin; {@code back} reopens the player's last screen. */
    public void install(@Nonnull JavaPlugin plugin, @Nonnull Consumer<PlayerRef> back) {
        this.back = back;
        plugin.getEventRegistry().registerGlobal(PlayerDisconnectEvent.class, event -> {
            active.remove(event.getPlayerRef());
            onMap.remove(event.getPlayerRef());
        });
        outbound = PacketAdapters.registerOutbound((PlayerPacketWatcher) (player, packet) -> {
            if (packet instanceof SetPage || packet instanceof CustomPage page && page.isInitial) {
                active.remove(player);
                if (packet instanceof SetPage set && set.page == Page.Map) onMap.add(player);
                else onMap.remove(player);
            }
        });
        inbound = PacketAdapters.registerInbound((PlayerPacketWatcher) (player, packet) -> {
            if (packet instanceof CustomPageEvent event && event.type == CustomPageEventType.Dismiss) dismiss(player);
            else if (packet instanceof UpdateWorldMapVisible map && !map.visible) leaveMap(player);
            else if (packet instanceof ClientOpenWindow || packet instanceof TeleportToWorldMapMarker || packet instanceof TeleportToWorldMapPosition) {
                active.computeIfPresent(player, (key, away) -> away.page == null ? null : away);
            }
        });
        open = true;
    }

    /** Stops observing packets and drops pending returns. */
    @Override
    public void close() {
        if (!open) return;
        open = false;
        PacketAdapters.deregisterInbound(inbound);
        PacketAdapters.deregisterOutbound(outbound);
        active.clear();
        onMap.clear();
    }

    /** Waits for the player to dismiss {@code page}. Anything else replacing or closing it ends the wait. */
    void follow(@Nonnull PlayerRef player, @Nonnull CustomUIPage page) {
        var ref = player.getReference();
        if (open && ref != null && ref.isValid() && page.getLifetime() == CustomPageLifetime.CanDismiss) active.put(player, new Away(ref, page));
    }

    /** Waits for the player to leave the world map, if that is what the server just opened. */
    void followMap(@Nonnull PlayerRef player) {
        var ref = player.getReference();
        if (open && ref != null && ref.isValid() && onMap.contains(player)) active.put(player, new Away(ref, null));
    }

    // The client says the map closed, not why: the inventory opened from its header is told right after
    // shortcut: the Chapters tab of that header looks like a close and leads back too, until the client reports it
    private void leaveMap(@Nonnull PlayerRef player) {
        var pending = active.get(player);
        if (pending == null || pending.page != null || !pending.ref.isValid()) return;
        var world = pending.ref.getStore().getExternalData().getWorld();
        CompletableFuture.delayedExecutor(MAP_LEFT_MILLIS, TimeUnit.MILLISECONDS, world).execute(() -> comeBack(player, pending));
    }

    private void dismiss(@Nonnull PlayerRef player) {
        var pending = active.get(player);
        if (pending == null || pending.page == null) return;
        var ref = pending.ref;
        if (!ref.isValid() || !ref.equals(player.getReference())) {
            active.remove(player, pending);
            return;
        }
        var store = ref.getStore();
        var world = store.getExternalData().getWorld();
        // Packet watchers run before GamePacketHandler queues the native dismissal.
        world.execute(() -> {
            if (!ref.isValid() || !ref.equals(player.getReference()) || active.get(player) != pending) return;
            var component = store.getComponent(ref, Player.getComponentType());
            if (component == null || component.getPageManager().getCustomPage() != pending.page) return;
            world.execute(() -> comeBack(player, pending));
        });
    }

    // Unless something else opened meanwhile
    private void comeBack(@Nonnull PlayerRef player, @Nonnull Away pending) {
        var ref = pending.ref;
        if (!active.remove(player, pending) || !ref.isValid() || !ref.equals(player.getReference())) return;
        var component = ref.getStore().getComponent(ref, Player.getComponentType());
        if (component == null) return;
        var pages = component.getPageManager();
        if (pages.getCustomPage() == null && pages.getActiveServersidePage() == null
                && component.getWindowManager().getWindows().isEmpty()) back.accept(player);
    }

    /** @param page the page to be dismissed, {@code null} for the world map */
    private record Away(@Nonnull Ref<EntityStore> ref, @Nullable CustomUIPage page) {}
}
