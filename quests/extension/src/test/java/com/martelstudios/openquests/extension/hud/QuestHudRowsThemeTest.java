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
}
