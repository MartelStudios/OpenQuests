package com.martelstudios.openseries.cinematictheme.dialogues;

import com.martelstudios.opendialogues.api.DialogueRegistry;
import com.martelstudios.opendialogues.displays.impl.page.PageDisplay;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class CinematicDialoguesTest {

    @Test
    void registersThePageDisplayDialoguesName() {
        DialogueRegistry registry = new DialogueRegistry();

        // The service is only read when a dialogue opens
        CinematicDialogues.register(registry, null);

        assertInstanceOf(PageDisplay.class, registry.getDisplay("Cinematic"));
    }
}
