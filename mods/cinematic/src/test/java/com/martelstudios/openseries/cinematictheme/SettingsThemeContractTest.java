package com.martelstudios.openseries.cinematictheme;

import com.martelstudios.opensettings.themes.SettingsDocuments;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The settings theme is written for the current OpenSettings contract and dresses every document of
 * the screen, so no Classic piece shows among the cinematic ones.
 */
class SettingsThemeContractTest {

    private static final Path THEME = Path.of("src/main/resources/Server/OpenSettings/Themes/Cinematic.json");

    @Test
    void themeMatchesTheContract() throws IOException {
        String json = Files.readString(THEME);
        assertTrue(json.contains("\"Contract\": " + SettingsDocuments.CONTRACT + ","), "contract " + SettingsDocuments.CONTRACT);

        Set<String> keys = new TreeSet<>();
        Matcher matcher = Pattern.compile("\"(\\w+)\"\\s*:\\s*\"Cinematic/").matcher(json);
        while (matcher.find()) keys.add(matcher.group(1));
        assertEquals(new TreeSet<>(SettingsDocuments.KEYS), keys);
    }
}
