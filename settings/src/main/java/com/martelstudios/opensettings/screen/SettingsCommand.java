package com.martelstudios.opensettings.screen;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.permissions.provider.HytalePermissionsProvider;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.opennavigation.services.NavigationService;
import com.martelstudios.opensettings.SettingsRegistry;
import com.martelstudios.opensettings.api.SettingsPage;

import javax.annotation.Nonnull;

/**
 * Opens the settings screen where the player left it, or on the first page they may open.
 */
public class SettingsCommand extends AbstractPlayerCommand {

    private final SettingsRegistry registry;

    public SettingsCommand(@Nonnull SettingsRegistry registry) {
        super("osettings", "opensettings.commands.settings.desc");
        this.addAliases("settings");
        setPermissionGroups(HytalePermissionsProvider.GROUP_ADVENTURER);
        this.registry = registry;
    }

    @Override
    protected void execute(@Nonnull CommandContext context, @Nonnull Store<EntityStore> store, @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
        open(registry, playerRef);
    }

    /**
     * Resumes the screen where the player left it, or opens the first page they may see.
     */
    public static void open(@Nonnull SettingsRegistry registry, @Nonnull PlayerRef playerRef) {
        SettingsPage first = SettingsScreen.firstPage(registry, playerRef.getUuid());
        if (first == null) {
            playerRef.sendMessage(Message.translation("opensettings.screen.empty"));
            return;
        }
        NavigationService.get().resume(playerRef, SettingsRoutes.ROUTER, () -> SettingsRoutes.page(first));
    }
}
