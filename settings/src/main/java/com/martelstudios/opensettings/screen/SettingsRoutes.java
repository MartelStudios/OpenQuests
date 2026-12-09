package com.martelstudios.opensettings.screen;

import com.martelstudios.opennavigation.routers.RouterId;
import com.martelstudios.opennavigation.routes.Route;
import com.martelstudios.opennavigation.routes.StackRoute;
import com.martelstudios.opensettings.api.SettingsPage;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * The settings screen's places: one route per page, named {@code page:<namespace>:<key>}, so the
 * screen reopens on the page the player left it at.
 */
public final class SettingsRoutes {

    public static final String NAMESPACE = "opensettings";

    /** The screen's own navigation, kept between two openings. */
    public static final RouterId ROUTER = new RouterId(NAMESPACE, "settings");

    private static final String PAGE_PREFIX = "page:";

    private SettingsRoutes() {}

    /**
     * @return a fresh route to {@code page}; never shared, as a route holds one player's history.
     */
    @Nonnull
    public static Route page(@Nonnull SettingsPage page) {
        return new StackRoute(NAMESPACE, PAGE_PREFIX + page.namespace() + ":" + page.key());
    }

    /**
     * @return the namespace and key a route names, {@code null} for a route of another shape.
     */
    @Nullable
    static String[] target(@Nonnull Route route) {
        String name = route.getName();
        if (!name.startsWith(PAGE_PREFIX)) return null;

        String[] parts = name.substring(PAGE_PREFIX.length()).split(":", 2);
        return parts.length == 2 ? parts : null;
    }
}
