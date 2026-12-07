package com.martelstudios.openseries.cinematictheme;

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

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A Common document is all or nothing: the pack's themes define each named value the OpenQuests displays read from it.
 * The same check any theme pack can run against {@code JournalDocuments.commonNames()} and {@code HudDocuments.COMMON_NAMES}.
 */
class ThemeCommonTest {

    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final Path UI = RESOURCES.resolve("Common/UI/Custom");

    private static final Pattern COMMON_ENTRY = Pattern.compile("\"Common\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern NAMED_VALUE = Pattern.compile("(?m)^@([A-Za-z0-9]+)\\s*=");

    @Test
    void journalCommonDefinesTheContract() throws IOException {
        assertEquals(List.of(), missing("JournalThemes/Cinematic.json", JournalDocuments.commonNames()));
    }

    @Test
    void hudCommonDefinesTheContract() throws IOException {
        assertEquals(List.of(), missing("HudThemes/Cinematic.json", HudDocuments.COMMON_NAMES));
    }

    private static List<String> missing(String theme, Set<String> contract) throws IOException {
        Matcher common = COMMON_ENTRY.matcher(Files.readString(RESOURCES.resolve("Server/OpenQuests").resolve(theme)));
        if (!common.find()) return List.of(theme + " replaces no Common document");

        Set<String> defined = new TreeSet<>();
        Matcher named = NAMED_VALUE.matcher(Files.readString(UI.resolve(common.group(1))));
        while (named.find()) defined.add(named.group(1));

        List<String> missing = new ArrayList<>();
        for (String name : new TreeSet<>(contract)) if (!defined.contains(name)) missing.add(common.group(1) + " -> @" + name);
        return missing;
    }
}
