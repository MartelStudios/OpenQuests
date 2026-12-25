package com.martelstudios.openmenu.ui;

import com.google.gson.JsonParser;
import com.martelstudios.openmenu.domain.CommandPolicy;
import com.martelstudios.openmenu.themes.MenuDocuments;
import com.martelstudios.openmenu.themes.MenuThemes;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MenuResourcesTest {
    private static final Map<String, String> CONTROLS = Map.of(
            "Launcher", "Tabs Commands Shortcuts Status",
            "Tile", "Icon Mark Name",
            "Shortcut", "",
            "Bar", "All FarLeft Left Current Right FarRight",
            "Organize", "Rows Editor Title Command Add Feedback",
            "Eye", "Hide Shown Hidden");
    private static final Pattern TRANSLATION = Pattern.compile("%openmenu\\.([\\w.]+)");

    @Test
    void allThemesExposeTheSameControlsAndLocalizedText() throws IOException {
        var english = translations("en-US");
        var french = translations("fr-FR");
        assertEquals(english.keySet(), french.keySet());
        for (var failure : CommandPolicy.Failure.values()) {
            var key = "add." + failure.name().toLowerCase(Locale.ROOT);
            assertTrue(english.containsKey(key), key);
        }
        assertTrue(english.containsKey("settings." + MenuThemes.THEME.key()));
        assertTrue(french.getProperty("settings.rules").contains("Première règle"));
        verifyTheme(Path.of("src/main/resources"), "Classic", english);
        verifyTheme(Path.of("../mods/cinematic/src/main/resources"), "Cinematic", english);
        verifyTheme(Path.of("../mods/neon/src/main/resources"), "Neon", english);
    }

    private void verifyTheme(Path root, String name, Properties translations) throws IOException {
        Path definition = root.resolve("Server/OpenMenu/Themes/" + name + ".json");
        var theme = JsonParser.parseString(Files.readString(definition)).getAsJsonObject();
        assertEquals(MenuDocuments.CONTRACT, theme.get("Contract").getAsInt());
        var documents = theme.getAsJsonObject("Documents");
        assertEquals(CONTROLS.keySet(), documents.keySet());
        assertEquals(new HashSet<>(MenuDocuments.KEYS), documents.keySet());
        for (var entry : CONTROLS.entrySet()) {
            Path file = root.resolve("Common/UI/Custom").resolve(documents.get(entry.getKey()).getAsString());
            String ui = Files.readString(file);
            assertTrue(Files.isRegularFile(file.resolveSibling("Styles.ui")));
            for (String id : entry.getValue().split(" ")) {
                if (id.isEmpty()) continue;
                String selector = "#Menu" + id;
                assertTrue(ui.contains(selector + " {"), file + " " + selector);
            }
            if (entry.getKey().equals("Organize")) assertTrue(!ui.contains("@PageOverlay") && !ui.contains("#MenuSave"));
            var keys = TRANSLATION.matcher(ui);
            while (keys.find()) assertTrue(translations.containsKey(keys.group(1)), keys.group());
        }
    }

    @Test
    void hostScreensHaveRoomForTheBar() throws IOException {
        for (String mod : List.of("cinematic", "neon")) {
            var root = Path.of("../mods", mod, "src/main/resources/Common/UI/Custom", mod.equals("neon") ? "Neon" : "Cinematic");
            for (var host : Map.of("Quests/Pages/QuestPage.ui", "#BarCounts", "Settings/Frame.ui", "#BarTitle").entrySet()) {
                String page = Files.readString(root.resolve(host.getKey()));
                String bar = Files.readString(root.resolve(host.getKey()).resolveSibling("PageBar.ui"));
                assertTrue(page.contains("#Header {") && page.contains("#Heading {"), mod + " " + host.getKey());
                assertTrue(bar.contains("#OpenMenuBar {") && bar.contains(host.getValue() + " {"), mod + " " + host.getKey());
            }
        }
        String journal = Files.readString(Path.of("../quests/src/main/resources/Common/UI/Custom/OpenQuests/Pages/QuestPage.ui"));
        for (String id : List.of("#OpenMenuBar", "#Heading", "#BarCounts", "#FilterHeading")) assertTrue(journal.contains(id + " {"), id);
        assertTrue(Files.readString(Path.of("../settings/src/main/resources/Common/UI/Custom/OpenSettings/Classic/Frame.ui")).contains("#OpenMenuBar {"));
    }

    private Properties translations(String language) throws IOException {
        var properties = new Properties();
        Path file = Path.of("src/main/resources/Server/Languages", language, "openmenu.lang");
        try (var reader = Files.newBufferedReader(file)) {
            properties.load(reader);
        }
        return properties;
    }
}
