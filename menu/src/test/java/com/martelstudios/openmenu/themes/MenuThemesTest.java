package com.martelstudios.openmenu.themes;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MenuThemesTest {

    @Test
    void anyThemeReplacesOnlyTheDocumentsItNames() {
        var documents = MenuThemes.resolve(new MenuTheme(MenuDocuments.CONTRACT, Map.of(MenuDocuments.TILE, "ThirdParty/Tile.ui")));
        assertEquals("ThirdParty/Tile.ui", documents.get(MenuDocuments.TILE));
        assertEquals("OpenMenu/Classic/Bar.ui", documents.get(MenuDocuments.BAR));
    }

    @Test
    void missingOrOutdatedThemeFallsBackToClassic() {
        assertEquals(MenuDocuments.CLASSIC, MenuThemes.resolve(null));
        assertEquals(MenuDocuments.CLASSIC, MenuThemes.resolve(new MenuTheme(MenuDocuments.CONTRACT + 1, Map.of(MenuDocuments.TILE, "Old/Tile.ui"))));
    }
}
