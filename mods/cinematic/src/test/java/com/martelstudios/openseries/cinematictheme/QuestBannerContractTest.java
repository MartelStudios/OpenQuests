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
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Both banner documents of a HUD theme hold every element OpenQuests fills: a group per kind, each with every text level.
 */
class QuestBannerContractTest {

    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final Path UI = RESOURCES.resolve("Common/UI/Custom");

    private static final Pattern BANNER = Pattern.compile("\"Banner\"\\s*:\\s*\\{([^}]*)}");
    private static final List<String> KINDS = List.of("Successful", "Failed", "Abandoned");

    @Test
    void everyBannerDocumentHoldsTheContract() throws IOException {
        List<String> missing = new ArrayList<>();
        int banners = 0;
        try (Stream<Path> themes = Files.walk(RESOURCES.resolve("Server/OpenQuests/HudThemes"))) {
            for (Path theme : themes.filter(path -> path.toString().endsWith(".json")).toList()) {
                Matcher banner = BANNER.matcher(Files.readString(theme));
                if (!banner.find()) continue;
                banners++;
                int levels = Integer.parseInt(field(banner.group(1), "TextLevels\"\\s*:\\s*(\\d+)"));
                for (String key : List.of("In", "Out")) {
                    String document = field(banner.group(1), key + "\"\\s*:\\s*\"([^\"]+)\"");
                    missing.addAll(missing(document, Files.readString(UI.resolve(document)), levels));
                }
            }
        }

        assertFalse(banners == 0, "no theme of the pack declares a banner");
        assertEquals(List.of(), missing);
    }

    private static List<String> missing(String document, String content, int levels) {
        List<String> missing = new ArrayList<>();
        if (count(content, "#QuestBanner") != 1) missing.add(document + " #QuestBanner");
        for (String kind : KINDS) {
            int start = content.indexOf("#" + kind + " ");
            if (start < 0) {
                missing.add(document + " #" + kind);
                continue;
            }
            String group = content.substring(start, end(content, start));
            for (int n = 1; n <= levels; n++) {
                for (String name : List.of("#Text", "#Status", "#Title", "#Subtitle")) {
                    if (count(group, name + n + " ") != 1) missing.add(document + " #" + kind + " " + name + n);
                }
            }
        }
        return missing;
    }

    /** The end of the element block opening at start, by brace depth. */
    private static int end(String content, int start) {
        int depth = 0;
        for (int i = content.indexOf('{', start); i < content.length(); i++) {
            if (content.charAt(i) == '{') depth++;
            if (content.charAt(i) == '}' && --depth == 0) return i;
        }
        return content.length();
    }

    private static int count(String content, String token) {
        return content.split(Pattern.quote(token), -1).length - 1;
    }

    private static String field(String body, String regex) {
        Matcher matcher = Pattern.compile(regex).matcher(body);
        if (!matcher.find()) throw new AssertionError("missing " + regex + " in " + body);
        return matcher.group(1);
    }
}
