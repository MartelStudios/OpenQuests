package com.martelstudios.openquests.extension.hud;

import com.hypixel.hytale.protocol.packets.interface_.CustomUICommandType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.martelstudios.openquests.core.models.QuestState;
import com.martelstudios.openquests.extension.themes.Theme;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The tracker's lines are drawn from the theme, not from fixed paths.
 */
class QuestHudRowsThemeTest {

    @Test
    void rowUsesThemedDocument() {
        Theme theme = new Theme("Test", Map.of(HudDocuments.ROW, "OpenQuests/Themes/Test/Row.ui"), HudDocuments.CLASSIC);
        UICommandBuilder builder = new UICommandBuilder();

        QuestHudRows.appendRow(new QuestHudContext(builder, UUID.randomUUID(), theme), Message.raw("Fish"), QuestState.IN_PROGRESS);

        long appended = Arrays.stream(builder.getCommands())
                              .filter(command -> command.type == CustomUICommandType.Append && "OpenQuests/Themes/Test/Row.ui".equals(command.text))
                              .count();
        assertEquals(1, appended);
    }

    @Test
    void rendererDocumentMarksAnAbandonedQuest() {
        UICommandBuilder builder = new UICommandBuilder();

        QuestHudRows.appendRow(new QuestHudContext(builder, UUID.randomUUID()), "Mods/Fishing/FishRow.ui", Message.raw("Fish"), QuestState.ABANDONED);

        assertTrue(Arrays.stream(builder.getCommands()).anyMatch(command -> command.selector != null && command.selector.endsWith("#IconAbandoned.Visible") && command.data.contains("true")));
        assertTrue(Arrays.stream(builder.getCommands()).anyMatch(command -> command.selector != null && command.selector.endsWith("#IconFailed.Visible") && command.data.contains("false")));
    }

    @Test
    void doneTitleLeavesTheQuestTitleClean() {
        Message title = Message.raw("Fish");

        QuestHudRows.appendRow(new QuestHudContext(new UICommandBuilder(), UUID.randomUUID()), title, QuestState.SUCCESSFUL);

        assertNotEquals(Boolean.TRUE, title.getFormattedMessage().strikethrough);
    }
}
