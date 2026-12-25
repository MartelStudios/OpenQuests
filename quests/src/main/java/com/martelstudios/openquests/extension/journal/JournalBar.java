package com.martelstudios.openquests.extension.journal;

import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.openquests.extension.themes.Theme;
import com.martelstudios.openquests.extension.themes.ThemeCatalog;
import com.martelstudios.opensettings.api.OpenSettings;
import com.martelstudios.opensettings.api.PageBar;
import com.martelstudios.opensettings.api.PageBarProvider;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.function.Predicate;

/** Owns the optional navigation session independently of journal content redraws. */
final class JournalBar {
    private static final String SLOT = PageBar.SLOT;

    @Nullable
    private PageBar session;

    void open(@Nonnull PlayerRef player, @Nonnull Theme theme, @Nonnull Predicate<String> installed, @Nonnull UICommandBuilder ui, @Nonnull UIEventBuilder events) {
        close();
        mount(player, theme, installed, OpenSettings.get()::createPageBar, ui, events);
    }

    void mount(@Nonnull PlayerRef player, @Nonnull Theme theme, @Nonnull Predicate<String> installed, @Nonnull PageBarProvider provider,
               @Nonnull UICommandBuilder ui, @Nonnull UIEventBuilder events) {
        String page = theme.document(JournalDocuments.PAGE);
        boolean classic = page.equals(JournalDocuments.CLASSIC.get(JournalDocuments.PAGE));
        String folder = theme.id() + "/Quests/Pages/";
        String slot = folder + "PageBar.ui";
        if (!classic && (!page.equals(folder + "QuestPage.ui") || !installed.test("UI/Custom/" + slot))) return;

        session = provider.create(player, "openquests:journal", classic ? ThemeCatalog.DEFAULT : theme.id()).orElse(null);
        if (session == null) return;
        if (classic) {
            ui.set(SLOT + ".Visible", true).set("#BarCounts.Visible", true).set("#FilterHeading.Visible", false);
        } else {
            ui.append("#Header", slot);
        }
        ui.set("#Heading.Visible", false);
        session.render(SLOT, ui, events);
    }

    boolean redraw(@Nullable String token, @Nonnull UICommandBuilder ui, @Nonnull UIEventBuilder events) {
        if (session == null || token == null || session.handle(token, () -> true) != PageBar.Result.REDRAW) return false;
        ui.clear(SLOT);
        session.render(SLOT, ui, events);
        return true;
    }

    /** @return the label the number of quests goes to, that of the bar once it heads the page. */
    @Nonnull
    String countsLabel() {
        return session == null ? "#Counts" : "#BarCounts";
    }

    void close() {
        if (session != null) session.close();
        session = null;
    }
}
