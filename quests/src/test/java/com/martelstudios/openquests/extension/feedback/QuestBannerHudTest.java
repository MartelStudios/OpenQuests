package com.martelstudios.openquests.extension.feedback;

import com.hypixel.hytale.protocol.packets.interface_.CustomUICommand;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QuestBannerHudTest {

    private static final QuestBanner FAILED = new QuestBanner(QuestBannerKind.FAILED, Message.raw("Quest failed"), Message.raw("The cold forge"), null);

    @Test
    void showsOnlyTheCurrentLevel() {
        UICommandBuilder builder = new UICommandBuilder();
        QuestBannerHud.write(builder, FAILED, 2, 4);

        assertEquals("true", visibility(builder, "#Text2"));
        assertEquals("false", visibility(builder, "#Text1"));
        assertEquals("false", visibility(builder, "#Text4"));
    }

    @Test
    void showsOnlyTheBannerKind() {
        UICommandBuilder builder = new UICommandBuilder();
        QuestBannerHud.write(builder, FAILED, 1, 4);

        assertEquals("true", visibility(builder, "#Failed"));
        assertEquals("false", visibility(builder, "#Successful"));
        assertEquals("false", visibility(builder, "#Abandoned"));
    }

    @Test
    void hidesTheSubtitleWhenThereIsNone() {
        UICommandBuilder builder = new UICommandBuilder();
        QuestBannerHud.write(builder, FAILED, 1, 4);

        for (int level = 1; level <= 4; level++) assertEquals("false", visibility(builder, "#Subtitle" + level));
    }

    @Test
    void fillsTheTitleOfEveryLevel() {
        UICommandBuilder builder = new UICommandBuilder();
        QuestBannerHud.write(builder, FAILED, 1, 4);

        for (int level = 1; level <= 4; level++) {
            String selector = "#Title" + level + ".TextSpans";
            assertEquals(1, Arrays.stream(builder.getCommands()).filter(command -> selector.equals(command.selector)).count());
        }
    }

    private static String visibility(UICommandBuilder builder, String element) {
        String selector = element + ".Visible";
        CustomUICommand[] matching = Arrays.stream(builder.getCommands()).filter(command -> selector.equals(command.selector)).toArray(CustomUICommand[]::new);
        assertEquals(1, matching.length, selector);
        return matching[0].data.contains("true") ? "true" : "false";
    }
}
