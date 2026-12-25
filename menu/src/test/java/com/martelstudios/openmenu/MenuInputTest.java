package com.martelstudios.openmenu;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class MenuInputTest {
    @Test
    void defaultsToKAndCanReopenOnlyAfterDismissal() throws IOException {
        var path = Path.of("src/main/resources/Server/InputActions/OpenMenu", OpenMenuPlugin.OPEN_ACTION + ".json");
        assertEquals("K", JsonParser.parseString(Files.readString(path)).getAsJsonObject().get("Keycode").getAsString());
        assertFalse(OpenMenuPlugin.canOpen(true, false, false));
        assertFalse(OpenMenuPlugin.canOpen(false, true, false));
        assertFalse(OpenMenuPlugin.canOpen(false, false, true));
        assertTrue(OpenMenuPlugin.canOpen(false, false, false));
    }
}
