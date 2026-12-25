package com.martelstudios.openmenu.screen;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.martelstudios.openmenu.domain.MenuIds;
import com.martelstudios.openmenu.themes.MenuDocuments;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/** Draws the tabs as tiles of the menu page, and the player's shortcuts under them, but for the hidden ones. */
final class MenuTiles {

    private MenuTiles() {}

    /**
     * @param installed whether an image can be drawn; a tile without one keeps the theme's mark
     * @param runnable  whether the player may run a shortcut, left out otherwise
     * @param binder    listens to a selector for the tab or shortcut it opens
     * @return false when nothing is left to draw
     */
    static boolean render(@Nonnull UICommandBuilder ui, @Nonnull Map<String, String> documents, @Nonnull MenuDraft draft, @Nonnull UnaryOperator<String> translate,
                       @Nonnull Predicate<String> installed, @Nonnull Predicate<String> runnable, @Nonnull BiConsumer<String, String> binder) {
        int tabs = 0;
        int shortcuts = 0;
        for (String id : draft.visible()) {
            if (draft.hidden(id)) continue;
            String title = TabTitles.title(draft, id, translate);
            if (MenuIds.isShortcut(id)) {
                if (!runnable.test(id)) continue;
                String button = "#MenuShortcuts[" + shortcuts++ + "]";
                ui.append("#MenuShortcuts", documents.get(MenuDocuments.SHORTCUT));
                TabTitles.write(ui, button, title);
                binder.accept(button, id);
                continue;
            }

            String tile = "#MenuTabs[" + tabs++ + "]";
            ui.append("#MenuTabs", documents.get(MenuDocuments.TILE))
              .set(tile + " #MenuName.TextSpans", Message.raw(title));
            String icon = draft.icon(id);
            if (icon != null && installed.test(icon)) {
                ui.set(tile + " #MenuIcon.AssetPath", icon)
                  .set(tile + " #MenuIcon.Visible", true)
                  .set(tile + " #MenuMark.Visible", false);
            }
            binder.accept(tile, id);
        }
        ui.set("#MenuCommands.Visible", shortcuts > 0);
        return tabs + shortcuts > 0;
    }
}
