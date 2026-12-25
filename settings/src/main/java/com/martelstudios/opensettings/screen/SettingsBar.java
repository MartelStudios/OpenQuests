package com.martelstudios.opensettings.screen;

import com.hypixel.hytale.server.core.asset.common.CommonAssetRegistry;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.PageBar;
import com.martelstudios.opensettings.themes.SettingsDocuments;
import com.martelstudios.opensettings.themes.SettingsThemes;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.function.BooleanSupplier;

/**
 * Owns the settings screen's optional navigation session, from one draw to the next.
 */
final class SettingsBar {

    /** The settings screen as the bar knows it. */
    static final String PAGE_ID = "opensettings:settings";
    private static final String PAGE_TITLE = "#PageTitle";

    @Nullable
    private PageBar session;
    private String title = PAGE_TITLE;

    /**
     * Replaces the session and draws it on {@code frame}, when the theme has room for a bar.
     *
     * @return whether the screen now carries a bar.
     */
    boolean open(@Nonnull PlayerRef player, @Nonnull String frame, @Nonnull UICommandBuilder ui, @Nonnull UIEventBuilder events) {
        close();
        var settings = OpenSettings.get();
        String theme = settings.readServer(SettingsThemes.THEME);
        boolean classic = frame.equals(SettingsDocuments.CLASSIC.get(SettingsDocuments.FRAME));
        String slot = theme + "/Settings/PageBar.ui";
        if (!classic && (!frame.equals(theme + "/Settings/Frame.ui") || !CommonAssetRegistry.hasCommonAsset("UI/Custom/" + slot))) return false;

        session = settings.createPageBar(player, PAGE_ID, classic ? SettingsThemes.CLASSIC : theme).orElse(null);
        if (session == null) return false;

        if (classic) {
            ui.set(PageBar.SLOT + ".Visible", true);
        } else {
            ui.append("#Header", slot).set("#Heading.Visible", false);
            title = "#BarTitle";
        }
        session.render(PageBar.SLOT, ui, events);
        return true;
    }

    /**
     * @param mayLeave asked before anything that replaces the screen
     * @return whether the bar's contents were redrawn into {@code ui} and {@code events}.
     */
    boolean redraw(@Nullable String token, @Nonnull BooleanSupplier mayLeave, @Nonnull UICommandBuilder ui, @Nonnull UIEventBuilder events) {
        if (session == null || token == null || session.handle(token, mayLeave) != PageBar.Result.REDRAW) return false;
        ui.clear(PageBar.SLOT);
        session.render(PageBar.SLOT, ui, events);
        return true;
    }

    /** @return the label the open page's name goes to, that of the bar where it takes the heading's place. */
    @Nonnull
    String titleLabel() {
        return title;
    }

    boolean isOpen() {
        return session != null;
    }

    void close() {
        if (session != null) session.close();
        session = null;
        title = PAGE_TITLE;
    }
}
