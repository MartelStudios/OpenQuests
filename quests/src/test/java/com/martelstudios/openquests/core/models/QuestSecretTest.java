package com.martelstudios.openquests.core.models;

import com.martelstudios.openquests.core.TestQuestAsset;
import com.martelstudios.openquests.core.persistence.CodecJson;
import com.martelstudios.openquests.core.persistence.TestQuestProgression;
import com.martelstudios.openquests.extension.quests.composite.CompositeScene;
import com.martelstudios.openquests.extension.quests.composite.OpenQuestsCompositeAsset;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestSecretTest {

    @Test
    void anEmptySecretHidesEverythingUntilStarted() {
        QuestSecret secret = decode("{}");

        assertEquals(QuestVisibility.WHEN_STARTED, secret.getUntil());
        for (QuestSecret.Part part : QuestSecret.Part.values()) assertFalse(secret.shows(part));
        assertNull(secret.getHintKey());
        assertNull(secret.findError());
    }

    @Test
    void showListsTheReadableParts() {
        QuestSecret secret = decode("{\"Show\": [\"Rewards\", \"Title\"], \"HintKey\": \"pack.hint\"}");

        assertTrue(secret.shows(QuestSecret.Part.REWARDS));
        assertTrue(secret.shows(QuestSecret.Part.TITLE));
        assertFalse(secret.shows(QuestSecret.Part.OBJECTIVES));
        assertEquals("pack.hint", secret.getHintKey());
    }

    @Test
    void untilAlwaysIsRefused() {
        assertNotNull(decode("{\"Until\": \"Always\"}").findError());
    }

    @Test
    void aRunIsSecretUntilItsMoment() {
        TestQuestProgression run = new TestQuestProgression().withAsset(new TestQuestAsset().secret(new QuestSecret(QuestVisibility.WHEN_COMPLETED, null)));

        assertTrue(run.isVisible());
        assertTrue(run.isSecret());
        assertFalse(run.isListed());

        run.end(QuestState.SUCCESSFUL);

        assertFalse(run.isSecret());
        assertTrue(run.isListed());
    }

    @Test
    void aQuestWithoutASecretIsListedAsBefore() {
        assertFalse(new TestQuestProgression().withAsset(new TestQuestAsset()).isSecret());
        assertFalse(new TestQuestProgression().isSecret());
    }

    @Test
    void aStepOfASecretChainIsKeptSecretWithIt() {
        CompositeScene chain = new CompositeScene(OpenQuestsCompositeAsset.Operator.AND, QuestVisibility.ALWAYS).groupSecret(QuestVisibility.WHEN_COMPLETED);
        TestQuestProgression step = new TestQuestProgression() {
            @Override
            public AbstractCompositeQuestProgression<?> getParent() {
                return chain.group();
            }
        }.withAsset(new TestQuestAsset());

        assertFalse(step.isSecret());
        assertTrue(step.isKeptSecret());
        assertFalse(step.isListed());
    }

    private static QuestSecret decode(String json) {
        return CodecJson.decode(QuestSecret.CODEC, json, "secret");
    }
}
