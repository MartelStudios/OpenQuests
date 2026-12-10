package com.martelstudios.opensettings.screen;

import com.hypixel.hytale.protocol.InputKey;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DefaultKeysTest {

    @Test
    void namesTheKeyAndItsModifiers() {
        assertEquals("J", DefaultKeys.label(false, false, false, null, InputKey.J));
        assertEquals("Ctrl + Shift + 1", DefaultKeys.label(true, false, true, InputKey.Number1, null));
        assertNull(DefaultKeys.label(true, false, false, null, null));
    }
}
