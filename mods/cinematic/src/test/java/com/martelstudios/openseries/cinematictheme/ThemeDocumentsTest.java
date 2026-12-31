package com.martelstudios.openseries.cinematictheme;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Every document and texture the pack names exists, in the pack or in the mod it dresses.
 */
class ThemeDocumentsTest {

    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final Path UI = RESOURCES.resolve("Common/UI/Custom");
    private static final Path PACK_UI = UI.resolve("Cinematic");
    // A pack document may reuse a file of the mod it dresses, such as the graph view icons or the next arrow
    private static final Path OPEN_QUESTS_UI = Path.of("../../quests/src/main/resources/Common/UI/Custom");
    private static final Path OPEN_DIALOGUES_UI = Path.of("../../dialogues/src/main/resources/Common/UI/Custom");

    private static final Pattern RELATIVE_FILE = Pattern.compile("\"([^\"]+\\.(?:ui|png))\"");

    @Test
    void everyRelativeFileOfADocumentExists() throws IOException {
        List<String> missing = new ArrayList<>();
        try (Stream<Path> documents = Files.walk(PACK_UI)) {
            for (Path document : documents.filter(path -> path.toString().endsWith(".ui")).toList()) {
                Matcher matcher = RELATIVE_FILE.matcher(Files.readString(document));
                while (matcher.find()) {
                    Path target = UI.relativize(document.getParent().resolve(matcher.group(1)).normalize());
                    if (!exists(target)) missing.add(document + " -> " + matcher.group(1));
                }
            }
        }

        assertEquals(List.of(), missing);
    }

    @Test
    void everyThemeDocumentExists() throws IOException {
        List<String> missing = new ArrayList<>();
        try (Stream<Path> themes = Files.walk(RESOURCES.resolve("Server"))) {
            for (Path theme : themes.filter(path -> path.toString().endsWith(".json")).toList()) {
                Matcher matcher = RELATIVE_FILE.matcher(Files.readString(theme));
                while (matcher.find()) {
                    if (!exists(Path.of(matcher.group(1)))) missing.add(theme + " -> " + matcher.group(1));
                }
            }
        }

        assertEquals(List.of(), missing);
    }

    /**
     * @param path relative to {@code Common/UI/Custom}, or an icon under {@code Common}.
     */
    private static boolean exists(Path path) {
        // The game's own files (Common.ui, its buttons) are not in this repository to check
        if (path.startsWith("Common") || path.equals(Path.of("Common.ui"))) return true;
        // A theme card names its preview from Common
        if (path.startsWith("Icons")) return Files.exists(RESOURCES.resolve("Common").resolve(path));
        Path root = path.startsWith("OpenQuests") ? OPEN_QUESTS_UI : path.startsWith("OpenDialogues") ? OPEN_DIALOGUES_UI : UI;
        Path target = root.resolve(path);
        // The client falls back on the @2x texture when a plain one is missing
        Path doubled = target.resolveSibling(target.getFileName().toString().replace(".png", "@2x.png"));
        return Files.exists(target) || Files.exists(doubled);
    }
}
