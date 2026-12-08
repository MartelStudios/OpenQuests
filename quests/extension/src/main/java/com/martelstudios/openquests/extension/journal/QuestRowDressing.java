package com.martelstudios.openquests.extension.journal;

import com.hypixel.hytale.server.core.ui.Value;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.martelstudios.openquests.extension.themes.Theme;

import javax.annotation.Nonnull;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * How a theme dresses its own quest row: a style per state for the header, title and status, the
 * fold box, and the title line and bar of a tracked quest. A document a renderer supplies only
 * promises the base elements, so it is left as its author drew it.
 */
final class QuestRowDressing {

    private static final String HEADER_PREFIX = "RowHeader";
    private static final String STATUS_PREFIX = "RowStatus";
    private static final String STATUS_BACKGROUND_PREFIX = "RowStatusBackground";
    private static final String TITLE_PREFIX = "RowTitle";
    private static final String TITLE_TRACKED = "RowTitleTracked";
    private static final String TITLE_LINE_TRACKED = "TrackedTitleBackground";
    private static final String TOGGLE_OPEN = "ToggleOpen";
    private static final String TOGGLE_CLOSED = "ToggleClosed";

    /** The named values of the theme's common document this dressing reads. */
    static final Set<String> COMMON_NAMES = commonNames();

    private final Theme theme;

    QuestRowDressing(@Nonnull Theme theme) {
        this.theme = theme;
    }

    /**
     * Dresses the row at {@code rowSelector} if {@code document} is the theme's own row, and does
     * nothing otherwise.
     */
    void dress(@Nonnull UICommandBuilder builder, @Nonnull String rowSelector, @Nonnull String document,
               @Nonnull QuestMark mark, boolean open, boolean tracked) {
        if (!document.equals(theme.document(JournalDocuments.ROW))) return;

        builder.set(rowSelector + "#Header.Style", byMark(HEADER_PREFIX, mark))
               .set(rowSelector + "#Status.Style", byMark(STATUS_PREFIX, mark))
               .set(rowSelector + "#Status.Background", byMark(STATUS_BACKGROUND_PREFIX, mark))
               .set(rowSelector + "#ToggleBox.Background", QuestPageRows.common(theme, open ? TOGGLE_OPEN : TOGGLE_CLOSED))
               .set(rowSelector + "#Title.Style", tracked ? QuestPageRows.common(theme, TITLE_TRACKED) : byMark(TITLE_PREFIX, mark));

        if (tracked) {
            builder.set(rowSelector + "#TitleLine.Background", QuestPageRows.common(theme, TITLE_LINE_TRACKED))
                   .set(rowSelector + "#TrackedBar.Visible", true);
        }
    }

    @Nonnull
    private Value<String> byMark(@Nonnull String prefix, @Nonnull QuestMark mark) {
        return QuestPageRows.common(theme, QuestPageRows.valueName(prefix, mark));
    }

    @Nonnull
    private static Set<String> commonNames() {
        Set<String> names = new HashSet<>(Set.of(TITLE_TRACKED, TITLE_LINE_TRACKED, TOGGLE_OPEN, TOGGLE_CLOSED));
        for (String prefix : new String[]{HEADER_PREFIX, STATUS_PREFIX, STATUS_BACKGROUND_PREFIX, TITLE_PREFIX}) {
            Arrays.stream(QuestMark.values()).map(mark -> QuestPageRows.valueName(prefix, mark)).forEach(names::add);
        }
        return Set.copyOf(names);
    }
}
