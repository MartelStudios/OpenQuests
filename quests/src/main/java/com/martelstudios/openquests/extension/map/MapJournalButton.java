package com.martelstudios.openquests.extension.map;

import com.hypixel.hytale.protocol.Packet;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.protocol.packets.interface_.UpdateAnchorUI;
import com.hypixel.hytale.server.core.command.system.CommandManager;
import com.hypixel.hytale.server.core.event.events.player.PlayerDisconnectEvent;
import com.hypixel.hytale.server.core.event.events.player.PlayerReadyEvent;
import com.hypixel.hytale.server.core.io.adapter.PacketAdapters;
import com.hypixel.hytale.server.core.io.adapter.PacketFilter;
import com.hypixel.hytale.server.core.io.adapter.PlayerPacketWatcher;
import com.hypixel.hytale.server.core.modules.anchoraction.AnchorActionModule;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.martelstudios.openquests.extension.journal.JournalDocuments;
import com.martelstudios.openquests.extension.journal.commands.JournalCommand;
import com.martelstudios.openquests.extension.settings.QuestSettings;
import com.martelstudios.openquests.extension.themes.QuestThemes;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.SettingsChangedEvent;

import javax.annotation.Nonnull;
import java.util.concurrent.TimeUnit;

/**
 * The button opening the journal at the bottom of the map, in the one slot mods share there.
 * Whoever else uses it wins: the button only comes back once they empty it.
 */
final class MapJournalButton {

    private static final String ANCHOR = "MapServerContent";
    private static final String ACTION = "OpenQuests_OpenJournal";
    private static final String BUTTON = "#JournalButton";

    /** Long enough for the packet that emptied the slot to leave first. */
    private static final long RETURN_DELAY_MS = 250;

    private final JavaPlugin plugin;
    private final QuestThemes themes;
    private final MapSlot slot = new MapSlot();
    private final PacketFilter watcher;

    // Packets are watched on the thread sending them, so this tells ours from the others
    private final ThreadLocal<Boolean> sending = ThreadLocal.withInitial(() -> false);

    /**
     * Shows the button to every player entering a world, and follows the settings drawing it.
     */
    MapJournalButton(@Nonnull JavaPlugin plugin, @Nonnull QuestThemes themes) {
        this.plugin = plugin;
        this.themes = themes;

        AnchorActionModule.get().register(ACTION, (player, ref, store) -> CommandManager.get().handleCommand(player, JournalCommand.NAME));
        watcher = PacketAdapters.registerOutbound((PlayerPacketWatcher) this::watch);
        plugin.getEventRegistry().registerGlobal(PlayerReadyEvent.class, event -> {
            PlayerRef player = event.getPlayerRef().getStore().getComponent(event.getPlayerRef(), PlayerRef.getComponentType());
            if (player != null) show(player);
        });
        plugin.getEventRegistry().registerGlobal(PlayerDisconnectEvent.class, event -> slot.forget(event.getPlayerRef().getUuid()));
        plugin.getEventRegistry().register(SettingsChangedEvent.class, QuestSettings.NAMESPACE, event -> {
            if (event.getChanged().contains(QuestSettings.MAP_BUTTON) || event.getChanged().contains(QuestSettings.JOURNAL_THEME)) Universe.get().getPlayers().forEach(this::refresh);
        });
    }

    /**
     * Stops listening, as the packet watcher and the action outlive the plugin otherwise.
     */
    void shutdown() {
        PacketAdapters.deregisterOutbound(watcher);
        AnchorActionModule.get().unregister(ACTION);
    }

    private void watch(@Nonnull PlayerRef player, @Nonnull Packet packet) {
        if (!(packet instanceof UpdateAnchorUI anchor) || !ANCHOR.equals(anchor.anchorId) || sending.get()) return;

        boolean content = anchor.commands != null && anchor.commands.length > 0;
        if (slot.foreign(player.getUuid(), anchor.clear, content)) plugin.getTaskRegistry().schedule(() -> show(player), RETURN_DELAY_MS, TimeUnit.MILLISECONDS);
    }

    private void refresh(@Nonnull PlayerRef player) {
        if (OpenSettings.get().readServer(QuestSettings.MAP_BUTTON)) show(player);
        else if (!slot.isTaken(player.getUuid())) send(player, new UpdateAnchorUI(ANCHOR, true, null, null));
    }

    private void show(@Nonnull PlayerRef player) {
        if (!player.isValid() || slot.isTaken(player.getUuid()) || !OpenSettings.get().readServer(QuestSettings.MAP_BUTTON)) return;

        // A display of another mod may not know the key
        String document = themes.journalTheme().documents().getOrDefault(JournalDocuments.MAP_BUTTON, JournalDocuments.CLASSIC.get(JournalDocuments.MAP_BUTTON));
        UICommandBuilder commands = new UICommandBuilder().append(document);
        UIEventBuilder events = new UIEventBuilder().addEventBinding(CustomUIEventBindingType.Activating, BUTTON, EventData.of("action", ACTION), false);
        send(player, new UpdateAnchorUI(ANCHOR, true, commands.getCommands(), events.getEvents()));
    }

    private void send(@Nonnull PlayerRef player, @Nonnull UpdateAnchorUI packet) {
        sending.set(true);
        try {
            player.getPacketHandler().writeNoCache(packet);
        } finally {
            sending.remove();
        }
    }
}
