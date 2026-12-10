package com.martelstudios.openquests.extension.journal.commands;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.opennavigation.services.NavigationService;
import com.martelstudios.openquests.extension.journal.navigation.JournalRoutes;

import javax.annotation.Nonnull;

/**
 * Opens the quest journal. Extends {@link AbstractPlayerCommand} because opening a page touches
 * the entity store, which only answers on its world thread.
 * <p>
 * Resumes the journal's own navigation rather than opening a page, so the journal reopens where the
 * player left it. Only the first opening roots it, on the quests tab.
 */
public class JournalCommand extends AbstractPlayerCommand {

    /** The command's full name, which other mods cannot take over as they can an alias. */
    public static final String NAME = "ojournal";

    public JournalCommand() {
        super(NAME, "openquests.commands.journal.desc");
        this.addAliases("journal", "quests");
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store, @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
        NavigationService.get().resume(playerRef, JournalRoutes.ROUTER, () -> JournalRoutes.journal(JournalRoutes.TAB_QUESTS));
    }
}
