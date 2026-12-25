package com.martelstudios.openmenu;

import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.protocol.packets.interface_.Page;
import com.hypixel.hytale.server.core.command.system.CommandManager;
import com.hypixel.hytale.server.core.command.system.pages.CommandListPage;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.PageManager;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.openmenu.api.OpenMenu;
import com.martelstudios.openmenu.api.TabSpec;

import javax.annotation.Nonnull;

/** The game's own screens, offered as tabs: the world map and the command list. */
final class GameTabs {
    private GameTabs() {}

    static void register(@Nonnull OpenMenu registry) {
        registry.register(new TabSpec("openmenu:map", "openmenu.tab.map", 15, null, "Icons/ItemsGenerated/Deco_Map.png"), GameTabs::hasMap, player -> {
            var ref = player.getReference();
            var pages = pages(ref);
            // Opened straight over a custom page, the map leaves the client deaf to Escape and to the map key
            pages.setPage(ref, ref.getStore(), Page.None);
            pages.setPage(ref, ref.getStore(), Page.Map, true);
        });
        registry.register(new TabSpec("openmenu:help", "openmenu.tab.help", 30, null, "Icons/ItemsGenerated/Deco_Scroll.png"), GameTabs::hasHelp, player -> {
            // The page /help opens, but at once, for Escape to lead back to the menu
            var ref = player.getReference();
            pages(ref).openCustomPage(ref, ref.getStore(), new CommandListPage(player));
        });
    }

    private static boolean hasMap(@Nonnull PlayerRef player) {
        var ref = player.getReference();
        return ref != null && ref.isValid() && ref.getStore().getExternalData().getWorld().getWorldMapManager().isWorldMapEnabled();
    }

    private static boolean hasHelp(@Nonnull PlayerRef player) {
        var command = CommandManager.get().resolveCommand("help");
        return command != null && command.hasPermission(player);
    }

    @Nonnull
    private static PageManager pages(@Nonnull Ref<EntityStore> ref) {
        return ref.getStore().getComponent(ref, Player.getComponentType()).getPageManager();
    }
}
