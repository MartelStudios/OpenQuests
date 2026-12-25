package com.martelstudios.openmenu.screen;

import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.opennavigation.routers.RouterId;
import com.martelstudios.opennavigation.routes.StackRoute;
import com.martelstudios.opennavigation.services.NavigationService;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * The last OpenMenu screen a player stood on, for the length of their session: the menu, or the tab
 * of a page drawing the bar. Call on the player's world thread.
 */
final class MenuMemory {

    /** The menu itself. No tab can take this name, theirs being {@code namespace:key}. */
    static final String MENU = "menu";

    private static final String NAMESPACE = "openmenu";
    private static final RouterId ROUTER = new RouterId(NAMESPACE, "menu");

    void remember(@Nonnull PlayerRef player, @Nonnull String screen) {
        if (!screen.equals(last(player))) NavigationService.get().root(player, ROUTER, new StackRoute(NAMESPACE, screen));
    }

    /** @return {@link #MENU}, a tab id, or {@code null} before the first screen. */
    @Nullable
    String last(@Nonnull PlayerRef player) {
        var route = NavigationService.get().getRoute(player, ROUTER);
        return route == null ? null : route.getName();
    }
}
