package com.martelstudios.openquests.extension.constraints.condition;

import com.martelstudios.openquests.core.models.QuestCompletions;
import com.martelstudios.openquests.core.models.QuestState;
import com.martelstudios.openquests.core.models.QuestTally;
import com.martelstudios.openquests.extension.quests.queststate.QuestRequirement;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static com.martelstudios.openquests.extension.constraints.ConstraintFixtures.asset;
import static com.martelstudios.openquests.extension.constraints.ConstraintFixtures.decode;
import static com.martelstudios.openquests.extension.constraints.ConstraintFixtures.tally;
import static com.martelstudios.openquests.extension.constraints.ConstraintFixtures.tryDecode;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequiresQuestConstraintTest {

    private static final QuestTally NOTHING = tally(QuestCompletions.NONE);
    private static final QuestTally WON_ONCE = tally(QuestCompletions.NONE.record(QuestState.SUCCESSFUL, null, null));
    private static final QuestTally FAILED_ONCE = tally(QuestCompletions.NONE.record(QuestState.FAILED, null, null));

    @Test
    void oneQuestInAnyListedStateIsEnoughByDefault() {
        QuestRequirement requirement = requirement("{\"QuestAssetId\": \"Intro\", \"States\": [\"Successful\", \"Failed\"]}");

        assertFalse(requirement.isMetBy(NOTHING));
        assertTrue(requirement.isMetBy(WON_ONCE));
        assertTrue(requirement.isMetBy(FAILED_ONCE));
    }

    @Test
    void aMaxOfZeroAsksForNone() {
        QuestRequirement requirement = requirement("{\"QuestAssetId\": \"Trial\", \"States\": [\"Failed\"], \"Min\": 0, \"Max\": 0}");

        assertTrue(requirement.isMetBy(WON_ONCE));
        assertFalse(requirement.isMetBy(FAILED_ONCE));
    }

    @Test
    void aMinAsksForSeveral() {
        QuestRequirement requirement = requirement("{\"QuestAssetId\": \"Hunt\", \"States\": [\"Successful\"], \"Min\": 2}");

        assertFalse(requirement.isMetBy(WON_ONCE));
        assertTrue(requirement.isMetBy(tally(QuestCompletions.NONE.record(QuestState.SUCCESSFUL, null, null).record(QuestState.SUCCESSFUL, null, null))));
    }

    @Test
    void aRangeThatCannotBeMetOrIsAlwaysMetIsRefusedAtBoot() {
        assertNotNull(decode(OpenQuestsRequiresQuestConstraint.CODEC, "{\"QuestAssetId\": \"Intro\", \"Min\": 3, \"Max\": 1}").validate(asset()));
        assertNotNull(decode(OpenQuestsRequiresQuestConstraint.CODEC, "{\"QuestAssetId\": \"Intro\", \"Min\": 0}").validate(asset()));
        assertNull(decode(OpenQuestsRequiresQuestConstraint.CODEC, "{\"QuestAssetId\": \"Intro\"}").validate(asset()));
    }

    @Test
    void aMissingQuestOrANegativeCountDoesNotDecode() {
        assertNull(tryDecode(OpenQuestsRequiresQuestConstraint.CODEC, "{\"QuestAssetId\": \"Intro\", \"Min\": -1}"));
        assertNull(tryDecode(OpenQuestsRequiresQuestConstraint.CODEC, "{\"QuestAssetId\": \"Intro\", \"States\": []}"));
    }

    @Test
    void aListSumsTheTalliesOfItsQuests() {
        QuestRequirement requirement = requirement("{\"QuestAssetIds\": [\"A\", \"B\"], \"States\": [\"Successful\"], \"Min\": 2}");
        Map<String, QuestTally> tallies = Map.of("A", WON_ONCE, "B", WON_ONCE);

        assertTrue(requirement.isMetBy(id -> tallies.getOrDefault(id, NOTHING)));
        assertFalse(requirement.isMetBy(id -> id.equals("A") ? WON_ONCE : NOTHING));
    }

    @Test
    void oneIdOrOneListIsRequired() {
        assertNotNull(decode(OpenQuestsRequiresQuestConstraint.CODEC, "{\"QuestAssetId\": \"A\", \"QuestAssetIds\": [\"B\"]}").validate(asset()));
        assertNotNull(decode(OpenQuestsRequiresQuestConstraint.CODEC, "{\"States\": [\"Successful\"]}").validate(asset()));
        assertNull(decode(OpenQuestsRequiresQuestConstraint.CODEC, "{\"QuestAssetIds\": [\"A\"]}").validate(asset()));
    }

    private static QuestRequirement requirement(String json) {
        return decode(OpenQuestsRequiresQuestConstraint.CODEC, json).getRequirement();
    }
}
