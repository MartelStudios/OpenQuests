package com.martelstudios.openmenu.screen;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.modules.i18n.I18nModule;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.martelstudios.openmenu.domain.MenuIds;

import javax.annotation.Nonnull;
import java.util.function.UnaryOperator;

/** The names tabs and shortcuts go by on screen. */
final class TabTitles {

    private static final int CAPTION_LENGTH = 14;

    private TabTitles() {}

    /**
     * @param translate a title key in the player's language, {@code null} when it has no text
     * @return a shortcut's own title, or a tab's in the player's language.
     */
    @Nonnull
    static String title(@Nonnull MenuDraft draft, @Nonnull String id, @Nonnull UnaryOperator<String> translate) {
        String title = draft.title(id);
        String translated = MenuIds.isShortcut(id) ? null : translate.apply(title);
        return translated == null ? title : translated;
    }

    @Nonnull
    static UnaryOperator<String> translator(@Nonnull PlayerRef player) {
        return key -> I18nModule.get().getMessage(player.getLanguage(), key);
    }

    /** Names a small button, a tooltip holding the title whole only when it had to be cut. */
    static void write(@Nonnull UICommandBuilder ui, @Nonnull String button, @Nonnull String title) {
        String caption = caption(title);
        ui.set(button + ".Text", caption);
        if (!caption.equals(title)) ui.set(button + ".TooltipTextSpans", Message.raw(title));
    }

    /** Cuts a title to the room of a small button. */
    @Nonnull
    static String caption(@Nonnull String title) {
        return title.codePointCount(0, title.length()) > CAPTION_LENGTH
                ? title.substring(0, title.offsetByCodePoints(0, CAPTION_LENGTH - 1)) + "…" : title;
    }
}
