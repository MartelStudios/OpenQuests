package com.martelstudios.openquests.extension.themes;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThemeCatalogTest {

    private static final Map<String, String> CLASSIC_DOCUMENTS = Map.of("Page", "Classic/Page.ui", "Row", "Classic/Row.ui");

    private static final ThemeCatalog.DisplayContract CLASSIC = new ThemeCatalog.DisplayContract("Classic", 1, CLASSIC_DOCUMENTS);

    private final Map<String, ThemeDeclaration> declared = new LinkedHashMap<>();

    private final List<String> warnings = new ArrayList<>();

    private ThemeCatalog catalog() {
        return new ThemeCatalog(Map.of(CLASSIC.id(), CLASSIC), declared::get, declared::values, warnings::add);
    }

    private void declare(String id, String display, int contract, Map<String, String> documents) {
        declared.put(id, new ThemeDeclaration(id, display, contract, documents));
    }

    @Test
    void missingKeyFallsBackToDisplay() {
        declare("Cinematic", "Classic", 1, Map.of("Row", "Cinematic/Row.ui"));

        Theme theme = catalog().resolve("Cinematic");

        assertEquals("Cinematic", theme.id());
        assertEquals("Classic/Page.ui", theme.document("Page"));
        assertEquals("Cinematic/Row.ui", theme.document("Row"));
    }

    @Test
    void unknownKeyThrows() {
        Theme theme = catalog().resolve("Classic");

        assertThrows(IllegalArgumentException.class, () -> theme.document("Nope"));
    }

    @Test
    void unknownThemeResolvesClassicAndWarnsOnce() {
        ThemeCatalog catalog = catalog();

        assertEquals("Classic", catalog.resolve("Gone").id());
        assertEquals("Classic", catalog.resolve("Gone").id());
        assertEquals(1, warnings.size());
    }

    @Test
    void themeOfARemovedPackResolvesClassicWithAWarning() {
        declare("Classic", "Classic", 1, Map.of());

        Theme theme = catalog().resolve("Cinematic");

        assertEquals("Classic", theme.id());
        assertEquals("Classic/Row.ui", theme.document("Row"));
        assertEquals(1, warnings.size());
        assertTrue(warnings.getFirst().contains("Cinematic"));
    }

    @Test
    void wrongContractIsUnavailable() {
        declare("Classic", "Classic", 1, Map.of());
        declare("Future", "Classic", 2, Map.of());

        ThemeCatalog catalog = catalog();

        assertEquals(List.of("Classic"), catalog.available());
        assertEquals("Classic", catalog.resolve("Future").id());
    }

    @Test
    void unregisteredDisplayIsUnavailable() {
        declare("Classic", "Classic", 1, Map.of());
        declare("Branches", "Tree", 1, Map.of());

        assertEquals(List.of("Classic"), catalog().available());
    }

    @Test
    void misspelledKeyIsIgnoredWithWarning() {
        declare("Cinematic", "Classic", 1, Map.of("Rwo", "Cinematic/Row.ui"));

        Theme theme = catalog().resolve("Cinematic");

        assertEquals("Classic/Row.ui", theme.document("Row"));
        assertEquals(1, warnings.size());
        assertTrue(warnings.getFirst().contains("Rwo"));
    }

    @Test
    void availableIsSorted() {
        declare("Classic", "Classic", 1, Map.of());
        declare("Cinematic", "Classic", 1, Map.of());

        assertEquals(List.of("Cinematic", "Classic"), catalog().available());
    }
}
