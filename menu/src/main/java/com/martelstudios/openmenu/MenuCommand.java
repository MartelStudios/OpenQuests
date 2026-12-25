package com.martelstudios.openmenu;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.openmenu.screen.MenuLauncher;

import javax.annotation.Nonnull;

final class MenuCommand extends AbstractPlayerCommand {
    private final MenuLauncher launcher;

    MenuCommand(@Nonnull MenuLauncher launcher) {
        super("omenu", "openmenu.commands.menu.desc");
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);
        this.launcher = launcher;
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store,
                           @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef player, @Nonnull World world) {
        launcher.resume(player);
    }
}
