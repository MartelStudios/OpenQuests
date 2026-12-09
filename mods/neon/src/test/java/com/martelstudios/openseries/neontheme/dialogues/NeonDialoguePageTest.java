package com.martelstudios.openseries.neontheme.dialogues;

import com.hypixel.hytale.protocol.Color;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NeonDialoguePageTest {

    @Test
    void bandLeansHalfwayFromBlue() {
        assertEquals("#0a2835", NeonDialoguePage.band(new Color((byte) 0, (byte) 0, (byte) 0), 100));
        assertEquals("#483b48", NeonDialoguePage.band(new Color((byte) 0xd0, (byte) 0x40, (byte) 0x40), 100));
    }

    @Test
    void pressedBandIsBrighter() {
        assertEquals("#0d3546", NeonDialoguePage.band(new Color((byte) 0, (byte) 0, (byte) 0), 133));
    }
}
