package com.martelstudios.openquests.extension.journal;

import com.hypixel.hytale.protocol.packets.interface_.CustomUICommandType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.martelstudios.openquests.extension.themes.Theme;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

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

    private static long appended(UICommandBuilder builder, String document) {
        return Arrays.stream(builder.getCommands())
                     .filter(command -> command.type == CustomUICommandType.Append && document.equals(command.text))
                     .count();
    }
}
