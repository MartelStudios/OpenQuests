package com.martelstudios.openquests.extension.feedback;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class QuestBannerLookTest {

    @Test
    void rejectsZeroTextLevels() {
        assertThrows(IllegalArgumentException.class, () -> new QuestBannerLook("a.ui", "b.ui", 0, 300, 3000, 600));
    }

    @Test
    void rejectsNegativeDurations() {
        assertThrows(IllegalArgumentException.class, () -> new QuestBannerLook("a.ui", "b.ui", 4, -1, 3000, 600));
    }

    @Test
    void keepsTheDeclaredValues() {
        QuestBannerLook look = new QuestBannerLook("a.ui", "b.ui", 4, 300, 3000, 600);

        assertEquals(4, look.textLevels());
        assertEquals("b.ui", look.out());
    }

    @Test
    void aDeclarationWithoutDurationsTakesThePrototypeTimings() {
        QuestBannerLook.Declaration declaration = new QuestBannerLook.Declaration();
        declaration.in = "a.ui";
        declaration.out = "b.ui";
        declaration.textLevels = 4;

        assertEquals(new QuestBannerLook("a.ui", "b.ui", 4, 300, 3000, 600), declaration.toLook());
    }

    @Test
    void anIncompleteDeclarationHasNoLook() {
        QuestBannerLook.Declaration declaration = new QuestBannerLook.Declaration();
        declaration.in = "a.ui";

        assertNull(declaration.toLook());
    }

    @Test
    void anIncompleteDeclarationSaysWhatIsMissing() {
        QuestBannerLook.Declaration declaration = new QuestBannerLook.Declaration();
        declaration.in = "a.ui";

        assertEquals("Out and TextLevels are required", declaration.problem());
    }

    @Test
    void anOutOfRangeDeclarationSaysWhy() {
        QuestBannerLook.Declaration declaration = new QuestBannerLook.Declaration();
        declaration.in = "a.ui";
        declaration.out = "b.ui";
        declaration.textLevels = 0;

        assertEquals("A banner needs at least one text level", declaration.problem());
    }

    @Test
    void aValidDeclarationHasNoProblem() {
        QuestBannerLook.Declaration declaration = new QuestBannerLook.Declaration();
        declaration.in = "a.ui";
        declaration.out = "b.ui";
        declaration.textLevels = 4;

        assertNull(declaration.problem());
    }
}
