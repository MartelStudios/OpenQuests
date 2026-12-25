package com.martelstudios.openquests.extension.journal;

import com.hypixel.hytale.codec.ExtraInfo;
import com.hypixel.hytale.protocol.packets.interface_.CustomUICommandType;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.martelstudios.openquests.extension.themes.Theme;
import com.martelstudios.opensettings.api.PageBar;
import org.bson.BsonDocument;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.*;

class JournalBarTest {
    private static final Theme CLASSIC = new Theme("Classic", Map.of(), JournalDocuments.CLASSIC);
    private final JournalBar bar = new JournalBar();
    private final UICommandBuilder ui = new UICommandBuilder();
    private final UIEventBuilder events = new UIEventBuilder();
    private final TestBar session = new TestBar();

    @Test
    void noProviderLeavesTheOriginalJournalUntouched() {
        bar.mount(null, CLASSIC, path -> false, (player, id, theme) -> Optional.empty(), ui, events);
        assertFalse(bar.redraw("next", ui, events));
        assertEquals(0, ui.getCommands().length);
        assertEquals("#Counts", bar.countsLabel());
    }

    @Test
    void classicHidesTheHeadingAndRedrawsOnlyTheNavigationSlot() {
        bar.mount(null, CLASSIC, path -> false, (player, id, theme) -> {
            assertEquals("openquests:journal", id);
            assertEquals("Classic", theme);
            return Optional.of(session);
        }, ui, events);
        assertEquals(List.of("#OpenMenuBar.Visible", "#BarCounts.Visible", "#FilterHeading.Visible", "#Heading.Visible", "#OpenMenuBar"),
                Arrays.stream(ui.getCommands()).map(command -> command.selector).toList());

        var update = new UICommandBuilder();
        assertFalse(bar.redraw(null, update, events));
        assertFalse(bar.redraw("stale", update, events));
        assertFalse(bar.redraw("leave", update, events));
        assertEquals(0, update.getCommands().length);
        assertTrue(bar.redraw("next", update, events));
        assertEquals(List.of(CustomUICommandType.Clear, CustomUICommandType.Append),
                Arrays.stream(update.getCommands()).map(command -> command.type).toList());
        assertTrue(Arrays.stream(update.getCommands()).allMatch(command -> "#OpenMenuBar".equals(command.selector)));
        bar.close();
        assertTrue(session.closed);
        assertFalse(bar.redraw("next", update, events));
    }

    @Test
    void packsRequireAnInstalledSlotMatchingTheResolvedPage() {
        for (String name : List.of("Cinematic", "Neon")) {
            String folder = name + "/Quests/Pages/";
            String slot = folder + "PageBar.ui";
            var theme = new Theme(name, Map.of(JournalDocuments.PAGE, folder + "QuestPage.ui"), JournalDocuments.CLASSIC);
            var commands = new UICommandBuilder();
            bar.mount(null, theme, path -> false, (player, id, selected) -> fail("Legacy pack"), commands, events);
            assertEquals(0, commands.getCommands().length);
            bar.mount(null, theme, path -> path.equals("UI/Custom/" + slot), (player, id, selected) -> {
                assertEquals(name, selected);
                return Optional.of(new TestBar());
            }, commands, events);
            assertEquals(slot, commands.getCommands()[0].text);
            assertEquals("#Header", commands.getCommands()[0].selector);
            assertEquals("#Heading.Visible", commands.getCommands()[1].selector);
            assertEquals("#OpenMenuBar", commands.getCommands()[2].selector);
            assertEquals("#BarCounts", bar.countsLabel());
            bar.close();
        }
    }

    @Test
    void journalCodecAcceptsBarTokensWithoutChangingTabActions() {
        var event = QuestPage.QuestPageEventData.CODEC.decode(
                BsonDocument.parse("{\"Action\":\"OpenMenuBar\",\"Target\":\"opaque\"}"), ExtraInfo.THREAD_LOCAL.get());
        assertEquals(PageBar.ACTION, event.getAction());
        assertEquals("opaque", event.getTarget());
        assertNotEquals(QuestPage.QuestPageEventData.ACTION_TAB, event.getAction());
    }

    private static final class TestBar implements PageBar {
        private boolean closed;

        @Override
        public void render(String slot, UICommandBuilder ui, UIEventBuilder events) {
            ui.append(slot, "OpenMenu/Classic/Bar.ui");
        }

        @Override
        public Result handle(String token, BooleanSupplier mayLeave) {
            return switch (token) {
                case "next" -> Result.REDRAW;
                case "leave" -> mayLeave.getAsBoolean() ? Result.HANDLED : fail("Unexpected veto");
                default -> Result.IGNORED;
            };
        }

        @Override
        public void close() {
            closed = true;
        }
    }
}
