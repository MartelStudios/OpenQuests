package com.martelstudios.openmenu.screen;

import com.hypixel.hytale.server.core.universe.PlayerRef;

import javax.annotation.Nonnull;

/**
 * The menu's own permission nodes, beyond the one of its command.
 */
public final class MenuPermissions {

    /** Having a menu of one's own, without which the player gets the server's. */
    public static final String ORGANIZE = "openmenu.organize";
    /** Seeing, running and creating personal shortcuts. */
    public static final String USE_SHORTCUTS = "openmenu.shortcuts.use";

    private MenuPermissions() {}

    /** @return whether the player may have a menu of their own. */
    public static boolean mayOrganize(@Nonnull PlayerRef player) {
        return player.hasPermission(ORGANIZE);
    }

    static boolean mayUseShortcuts(@Nonnull PlayerRef player) {
        return player.hasPermission(USE_SHORTCUTS);
    }
}
