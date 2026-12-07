package com.martelstudios.openquests.extension.journal;

import com.hypixel.hytale.protocol.packets.interface_.CustomUICommandType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.martelstudios.openquests.extension.themes.Theme;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The journal's shared lines are drawn from the theme, not from fixed paths.
 */
class QuestPageRowsThemeTest {

    private static final Theme THEME = new Theme("Test", Map.of(JournalDocuments.LINE_ROW, "OpenQuests/Themes/Test/LineRow.ui",
                                                                JournalDocuments.ITEM_LINE, "OpenQuests/Themes/Test/ItemLine.ui"), JournalDocuments.CLASSIC);

    @Test
    void lineUsesThemedDocument() {
        UICommandBuilder builder = new UICommandBuilder();
        QuestPageContext context = new QuestPageContext(builder, new UIEventBuilder(), QuestPageContext.NO_LOOKUP, UUID.randomUUID(), THEME);

        QuestPageRows.appendLine(context, Message.raw("Wood"));
        QuestPageRows.appendItemLine(context, null, Message.raw("Plank"), "3");

        assertEquals(1, appended(builder, "OpenQuests/Themes/Test/LineRow.ui"));
        assertEquals(1, appended(builder, "OpenQuests/Themes/Test/ItemLine.ui"));
    }

    @Test
    void trackedFrameTouchesOnlyTheRow() {
        UICommandBuilder builder = new UICommandBuilder();
        QuestPageContext context = new QuestPageContext(builder, new UIEventBuilder(), QuestPageContext.NO_LOOKUP, UUID.randomUUID(), THEME);

        QuestPageRows.setTracked(context, "#QuestList[0] ");

        assertEquals(List.of("#QuestList[0].Background"), Arrays.stream(builder.getCommands()).map(command -> command.selector).toList());
    }

    @Test
    void requirementLineUsesThemedDocument() {
        Theme theme = new Theme("Test", Map.of(JournalDocuments.REQUIREMENT_LINE, "OpenQuests/Themes/Test/RequirementLine.ui"), JournalDocuments.CLASSIC);
        UICommandBuilder builder = new UICommandBuilder();
        QuestPageContext context = new QuestPageContext(builder, new UIEventBuilder(), QuestPageContext.NO_LOOKUP, UUID.randomUUID(), theme);

        String line = QuestPageRows.appendRequirementLine(context, Message.raw("Fishing"), Message.raw("finished"));

        assertEquals(1, appended(builder, "OpenQuests/Themes/Test/RequirementLine.ui"));
        assertTrue(Arrays.stream(builder.getCommands()).anyMatch(command -> (line + "#Link.TextSpans").equals(command.selector)));
    }

    @Test
    void valueNameJoinsThePrefixAndTheWords() {
        assertEquals("RowStatusInProgress", QuestPageRows.valueName("RowStatus", QuestMark.IN_PROGRESS));
    }

    private static long appended(UICommandBuilder builder, String document) {
        return Arrays.stream(builder.getCommands())
                     .filter(command -> command.type == CustomUICommandType.Append && document.equals(command.text))
                     .count();
    }
}
