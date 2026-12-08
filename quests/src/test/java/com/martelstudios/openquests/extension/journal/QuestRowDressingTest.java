package com.martelstudios.openquests.extension.journal;

import com.hypixel.hytale.protocol.packets.interface_.CustomUICommand;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.martelstudios.openquests.extension.themes.QuestThemes;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Only the theme's own row carries the elements its dressing writes; a renderer's document keeps the base contract.
 */
class QuestRowDressingTest {

    private static final String ROW = "#QuestList[0] ";

    private final QuestRowDressing dressing = new QuestRowDressing(QuestThemes.classicJournalTheme());

    @Test
    void dressesTheThemeRow() {
        UICommandBuilder builder = new UICommandBuilder();

        dressing.dress(builder, ROW, JournalDocuments.CLASSIC.get(JournalDocuments.ROW), QuestMark.FAILED, true, true);

        List<String> selectors = selectors(builder);
        assertTrue(selectors.containsAll(List.of(ROW + "#Header.Style", ROW + "#Status.Style", ROW + "#Status.Background",
                                                 ROW + "#ToggleBox.Background", ROW + "#Title.Style", ROW + "#TitleLine.Background",
                                                 ROW + "#TrackedBar.Visible")), selectors.toString());
    }

    @Test
    void leavesARendererDocumentUntouched() {
        UICommandBuilder builder = new UICommandBuilder();

        dressing.dress(builder, ROW, "Mods/Fishing/FishRow.ui", QuestMark.FAILED, true, true);

        assertEquals(List.of(), selectors(builder));
    }

    @Test
    void namesEveryStateOfTheRow() {
        assertTrue(QuestRowDressing.COMMON_NAMES.containsAll(List.of("RowHeaderInProgress", "RowStatusBackgroundLost", "RowTitleTracked", "ToggleOpen")));
    }

    private static List<String> selectors(UICommandBuilder builder) {
        return Arrays.stream(builder.getCommands()).map(command -> command.selector).toList();
    }
}
