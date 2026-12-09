package com.martelstudios.opensettings.themes;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SettingsThemesTest {

    private static final String CLASSIC_FRAME = SettingsDocuments.CLASSIC.get(SettingsDocuments.FRAME);

    @Test
    void unknownThemeFallsBackToClassic() {
        assertEquals(CLASSIC_FRAME, SettingsThemes.resolve(SettingsDocuments.FRAME, null));
    }

    @Test
    void missingKeyFallsBackToClassic() {
        SettingsTheme theme = new SettingsTheme(SettingsDocuments.CONTRACT, Map.of(SettingsDocuments.TOGGLE, "Dark/Toggle.ui"));

        assertEquals(CLASSIC_FRAME, SettingsThemes.resolve(SettingsDocuments.FRAME, theme));
    }

    @Test
    void wrongContractFallsBackToClassic() {
        SettingsTheme theme = new SettingsTheme(SettingsDocuments.CONTRACT + 1, Map.of(SettingsDocuments.FRAME, "Dark/Frame.ui"));

        assertEquals(CLASSIC_FRAME, SettingsThemes.resolve(SettingsDocuments.FRAME, theme));
    }

    @Test
    void themeDocumentWins() {
        SettingsTheme theme = new SettingsTheme(SettingsDocuments.CONTRACT, Map.of(SettingsDocuments.FRAME, "Dark/Frame.ui"));

        assertEquals("Dark/Frame.ui", SettingsThemes.resolve(SettingsDocuments.FRAME, theme));
    }

    @Test
    void everyKeyHasAClassicDocument() {
        for (String key : SettingsDocuments.KEYS) assertEquals("OpenSettings/Classic/" + key + ".ui", SettingsDocuments.CLASSIC.get(key));
    }
}
