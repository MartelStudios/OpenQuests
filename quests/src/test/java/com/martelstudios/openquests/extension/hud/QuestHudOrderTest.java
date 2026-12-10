package com.martelstudios.openquests.extension.hud;

import com.martelstudios.openquests.core.persistence.TestQuestProgression;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The tracker shows five quests at most, so which come first is which are seen.
 */
class QuestHudOrderTest {

    @Test
    void theLastQuestReceivedComesFirstAndAnUndatedOneLast() {
        TestQuestProgression undated = new TestQuestProgression();
        TestQuestProgression older = new TestQuestProgression();
        TestQuestProgression newer = new TestQuestProgression();
        older.onRegistered(Instant.ofEpochSecond(1));
        newer.onRegistered(Instant.ofEpochSecond(2));

        List<AbstractQuestProgression<?>> quests = new ArrayList<>(List.of(undated, older, newer));
        quests.sort(AbstractQuestProgression.MOST_RECENT_FIRST);

        assertEquals(List.of(newer, older, undated), quests);
    }
}
