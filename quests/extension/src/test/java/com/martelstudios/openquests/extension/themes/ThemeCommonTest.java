package com.martelstudios.openquests.extension.themes;

import com.martelstudios.openquests.extension.hud.HudDocuments;
import com.martelstudios.openquests.extension.journal.JournalDocuments;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A Common document is all or nothing: every theme shipped here defines each named value the displays read from it.
 */
class ThemeCommonTest {

    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final Path UI = RESOURCES.resolve("Common/UI/Custom");

    private static final Pattern COMMON_ENTRY = Pattern.compile("\"Common\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern NAMED_VALUE = Pattern.compile("(?m)^@([A-Za-z0-9]+)\\s*=");

    @Test
    void everyJournalCommonDefinesTheContract() throws IOException {
        assertEquals(List.of(), missing("JournalThemes", JournalDocuments.CLASSIC.get(JournalDocuments.COMMON), JournalDocuments.commonNames()));
    }

    @Test
    void everyHudCommonDefinesTheContract() throws IOException {
        assertEquals(List.of(), missing("HudThemes", HudDocuments.CLASSIC.get(HudDocuments.COMMON), HudDocuments.COMMON_NAMES));
    }

    @Test
    void classicFoldKeepsTheRowBackground() throws IOException {
        String row = Files.readString(UI.resolve(JournalDocuments.CLASSIC.get(JournalDocuments.ROW)));
        String common = Files.readString(UI.resolve(JournalDocuments.CLASSIC.get(JournalDocuments.COMMON)));
        Matcher box = Pattern.compile("#ToggleBox \\{[^}]*Background: (#[0-9a-fA-F]{6})").matcher(row);
        Matcher open = Pattern.compile("(?m)^@ToggleOpen = PatchStyle\\(Color: (#[0-9a-fA-F]{6})\\)").matcher(common);

        assertTrue(box.find() && open.find(), "ToggleBox or ToggleOpen not found");
        assertEquals(box.group(1), open.group(1));
    }

    private static List<String> missing(String themes, String classic, Set<String> contract) throws IOException {
        List<String> documents = new ArrayList<>(List.of(classic));
        try (Stream<Path> files = Files.list(RESOURCES.resolve("Server/OpenQuests").resolve(themes))) {
            for (Path file : files.toList()) {
                Matcher common = COMMON_ENTRY.matcher(Files.readString(file));
                if (common.find()) documents.add(common.group(1));
            }
        }

        List<String> missing = new ArrayList<>();
        for (String document : documents) {
            Set<String> defined = new TreeSet<>();
            Matcher named = NAMED_VALUE.matcher(Files.readString(UI.resolve(document)));
            while (named.find()) defined.add(named.group(1));
            for (String name : new TreeSet<>(contract)) if (!defined.contains(name)) missing.add(document + " -> @" + name);
        }
        return missing;
    }
}
