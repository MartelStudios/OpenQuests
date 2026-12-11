package com.martelstudios.openquests.extension.themes;

import com.martelstudios.openquests.extension.hud.HudDocuments;
import com.martelstudios.openquests.extension.journal.JournalDocuments;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestThemesTest {

    @Test
    void classicMapsCoverEveryKey() throws IllegalAccessException {
        assertCovers(JournalDocuments.class, JournalDocuments.CLASSIC);
        assertCovers(HudDocuments.class, HudDocuments.CLASSIC);
    }

    @Test
    void classicDisplaysOfferTheClassicDocuments() {
        assertTrue(QuestThemes.classicJournalTheme().document(JournalDocuments.ROW).equals(JournalDocuments.CLASSIC.get(JournalDocuments.ROW)));
        assertTrue(QuestThemes.classicHudTheme().document(HudDocuments.ROW).equals(HudDocuments.CLASSIC.get(HudDocuments.ROW)));
    }

    @Test
    void aThemeFromBeforeSecretsFallsBackToClassic() {
        Theme theme = new Theme("Old", Map.of(JournalDocuments.ROW, "Old/Row.ui"), JournalDocuments.CLASSIC);

        assertTrue(theme.document("GraphNodeSecret").endsWith("QuestPageGraphNodeSecret.ui"));
        assertTrue(theme.document("SecretLines").endsWith("QuestPageSecretLines.ui"));
    }

    private static void assertCovers(Class<?> documents, Map<String, String> classic) throws IllegalAccessException {
        for (Field field : documents.getFields()) {
            if (field.getType() != String.class || !Modifier.isStatic(field.getModifiers())) continue;
            String key = (String) field.get(null);
            assertTrue(classic.containsKey(key), key);
            assertTrue(classic.get(key).endsWith(".ui"), key);
        }
    }
}
