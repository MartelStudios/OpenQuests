package com.martelstudios.openquests.extension.journal;

import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Lines naming a quest the player runs without being allowed to know it.
 */
class QuestPageContextSecretTest {

    @Test
    void aRequirementSaysNothingOfAnAbsentQuest() {
        QuestPageContext context = context(QuestDisclosure.ABSENT);

        context.marking(QuestMark.SUCCESSFUL, () -> context.requiring("Hidden", () -> assertNull(context.getMark())));
        context.requiring("Hidden", () -> assertNull(context.getLinkTarget()));
    }

    @Test
    void aRequirementMarksAKnownQuest() {
        QuestPageContext context = context(QuestDisclosure.REVEALED);

        context.requiring("Known", () -> assertEquals(QuestMark.IN_PROGRESS, context.getMark()));
    }

    @Test
    void theStepsOfASecretAreAllLocked() {
        QuestPageContext context = context(QuestDisclosure.REVEALED);

        context.lockingMarks(() -> context.listing("Step", () -> assertEquals(QuestMark.LOCKED, context.getMark())));
        context.listing("Step", () -> assertEquals(QuestMark.IN_PROGRESS, context.getMark()));
    }

    @Test
    void anOptionIsNeverLeftOut() {
        QuestPageContext context = context(QuestDisclosure.ABSENT);

        assertTrue(context.leavesOut("Hidden"));
        context.offering(() -> assertFalse(context.leavesOut("Hidden")));
        assertFalse(context(QuestDisclosure.REVEALED).leavesOut("Known"));
    }

    private static QuestPageContext context(QuestDisclosure disclosure) {
        return new QuestPageContext(new UICommandBuilder(), new UIEventBuilder(), new QuestLookup() {
            @Override
            public boolean canOpen(String target) {
                return true;
            }

            @Override
            public QuestMark markOf(String target) {
                return QuestMark.IN_PROGRESS;
            }

            @Override
            public String grantedFrom(String sourceQuestId, String assetId) {
                return null;
            }

            @Override
            public QuestDisclosure disclosureOf(String target) {
                return disclosure;
            }
        }, UUID.randomUUID());
    }
}
