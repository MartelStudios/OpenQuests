package com.martelstudios.opendialogues.settings;

import com.martelstudios.opendialogues.displays.DisplayRule;
import com.martelstudios.opensettings.api.Component;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DialogueSettingsTest {

    @Test
    void onlyRulesUnderACatchAllAreMarkedAsNeverApplying() {
        List<Component.Entries.Row> rows = DialogueSettings.rows(List.of(new DisplayRule("tag:a", "Chat"), new DisplayRule("*", "Page"), new DisplayRule("tag:b", "Chat")));

        assertEquals(Arrays.asList(null, null, "opendialogues.settings.display.shadowed"), rows.stream().map(Component.Entries.Row::noteKey).toList());
    }
}
