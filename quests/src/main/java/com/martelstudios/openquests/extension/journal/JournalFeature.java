package com.martelstudios.openquests.extension.journal;

import com.hypixel.hytale.server.core.command.system.CommandManager;
import com.hypixel.hytale.server.core.event.events.player.PlayerInputActionEvent;
import com.hypixel.hytale.server.core.permissions.PermissionsModule;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.martelstudios.opennavigation.events.RouteChangedEvent;
import com.martelstudios.openquests.core.OpenQuestsServices;
import com.martelstudios.openquests.extension.journal.commands.JournalCommand;
import com.martelstudios.openquests.extension.journal.navigation.JournalRoutes;
import com.martelstudios.openquests.extension.themes.QuestThemes;
import com.martelstudios.openquests.extension.track.QuestTrackService;
import com.martelstudios.opensettings.api.KeyHint;
import com.martelstudios.opensettings.api.OpenSettings;

import javax.annotation.Nonnull;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The quest journal. A presentation choice rather than part of the quest system, so a server
 * wanting its own UI simply leaves this one out.
 */
public final class JournalFeature {

    /**
     * Lets a player lay chapters out from the journal's graph, writing their files. Under the
     * plugin's own base permission, the way its commands' permissions are named.
     */
    public static final String EDIT_PERMISSION = "martelstudios.openquests.journal.edit";

    /** The key opening the journal, an asset of {@code Server/InputActions}. */
    private static final String OPEN_ACTION = "OpenQuests_OpenJournal";

    private JournalFeature() {}

    /**
     * Registers the Classic display and opens the journal through whichever display the server's theme dresses.
     */
    public static JournalCommand register(@Nonnull JavaPlugin plugin, @Nonnull OpenQuestsServices services, @Nonnull QuestTrackService tracks, @Nonnull QuestThemes themes, @Nonnull Predicate<UUID> mapOpen) {
        themes.registerJournalDisplay(new ClassicJournalDisplay(services, tracks, mapOpen));

        // Granted the way world editing commands are; the groups are rebuilt once already at boot
        PermissionsModule.registerPermission(EDIT_PERMISSION, HytalePermissionsProvider.GROUP_WORLD_EDITOR);
        PermissionsModule.get().refreshVirtualGroups();

        var command = new JournalCommand(services);
        plugin.getCommandRegistry().registerCommand(command);
        plugin.registerInputAction(PlayerInputActionEvent.Started.class, OPEN_ACTION, JournalFeature::openByKey);
        OpenSettings.get().control(new KeyHint(OPEN_ACTION, "openquests.input.journal.hint", command::hasPermission));
        plugin.getEntityStoreRegistry().registerSystem(new QuestPageTickingSystem());
        plugin.getEventRegistry()
              .register(RouteChangedEvent.class, JournalRoutes.NAMESPACE, event -> themes.journalDisplay().show(event, themes.journalTheme()));
        return command;
    }

    /**
     * Runs the command, so the key answers to the same permission. An open page keeps the screen: the
     * key may be a letter typed in the journal's search field.
     */
    private static void openByKey(@Nonnull PlayerInputActionEvent.Started event) {
        if (event.getPlayer().getPageManager().getCustomPage() != null) return;

        CommandManager.get().handleCommand(event.getPlayerRefComponent(), JournalCommand.NAME);
    }
}
