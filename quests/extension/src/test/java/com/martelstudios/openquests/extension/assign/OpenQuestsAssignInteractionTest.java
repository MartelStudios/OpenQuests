package com.martelstudios.openquests.extension.assign;

import com.hypixel.hytale.protocol.InteractionState;
import com.martelstudios.openquests.core.assignments.AssignmentResult;
import org.bson.BsonDocument;
import org.bson.BsonInt32;
import org.bson.BsonString;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class OpenQuestsAssignInteractionTest {

    @Test
    void onlyNothingEligibleKeepsTheItem() {
        assertEquals(InteractionState.Finished, OpenQuestsAssignInteraction.stateOf(AssignmentResult.HANDED_OUT));
        assertEquals(InteractionState.Finished, OpenQuestsAssignInteraction.stateOf(AssignmentResult.MISSED));
        assertEquals(InteractionState.Failed, OpenQuestsAssignInteraction.stateOf(AssignmentResult.NOTHING_ELIGIBLE));
    }

    @Test
    void theParentQuestIsReadFromTheItem() {
        UUID quest = UUID.randomUUID();

        assertEquals(quest, OpenQuestsAssignInteraction.parentOf(new BsonDocument(OpenQuestsAssignInteraction.PARENT_QUEST_KEY, new BsonString(quest.toString()))));
    }

    @Test
    void aMissingOrMalformedParentIsNone() {
        assertNull(OpenQuestsAssignInteraction.parentOf(null));
        assertNull(OpenQuestsAssignInteraction.parentOf(new BsonDocument()));
        assertNull(OpenQuestsAssignInteraction.parentOf(new BsonDocument(OpenQuestsAssignInteraction.PARENT_QUEST_KEY, new BsonString("scroll"))));
        assertNull(OpenQuestsAssignInteraction.parentOf(new BsonDocument(OpenQuestsAssignInteraction.PARENT_QUEST_KEY, new BsonInt32(3))));
    }
}
