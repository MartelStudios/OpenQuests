package com.martelstudios.openquests.extension.constraints.time;

import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.QuestCompletions;
import com.martelstudios.openquests.core.models.QuestState;
import com.martelstudios.openquests.extension.quests.castspell.OpenQuestsCastSpellAsset;
import com.martelstudios.openquests.extension.quests.gather.OpenQuestsGatherAsset;
import com.martelstudios.openquests.extension.quests.quantity.HeldQuantityQuestAsset;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static com.martelstudios.openquests.extension.constraints.ConstraintFixtures.asset;
import static com.martelstudios.openquests.extension.constraints.ConstraintFixtures.request;
import static com.martelstudios.openquests.extension.constraints.ConstraintFixtures.decode;
import static com.martelstudios.openquests.extension.constraints.ConstraintFixtures.questStartedAt;
import static com.martelstudios.openquests.extension.constraints.ConstraintFixtures.tryDecode;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TimeConstraintsTest {

    private static final Instant START = Instant.parse("2026-09-26T12:00:00Z");

    @Test
    void aTimeLimitRunsFromTheStartOfTheQuest() {
        OpenQuestsTimeLimitConstraint constraint = decode(OpenQuestsTimeLimitConstraint.CODEC, "{\"Seconds\": 300}");

        assertEquals(Duration.ofMinutes(5), constraint.getDuration());
        assertEquals(START.plus(Duration.ofMinutes(5)), constraint.getDeadline(questStartedAt(START)));
    }

    @Test
    void aQuestThatNeverSaidWhenItStartedIsLeftUntimed() {
        OpenQuestsTimeLimitConstraint constraint = decode(OpenQuestsTimeLimitConstraint.CODEC, "{\"Seconds\": 300}");

        assertNull(constraint.getDeadline(questStartedAt(null)));
    }

    @Test
    void runningOutFailsUnlessTheAssetSaysOtherwise() {
        assertEquals(QuestState.FAILED, decode(OpenQuestsTimeLimitConstraint.CODEC, "{\"Seconds\": 60}").getExpiredState());
        assertEquals(QuestState.SUCCESSFUL, decode(OpenQuestsTimeLimitConstraint.CODEC, "{\"Seconds\": 60, \"OnExpire\": \"Successful\"}").getExpiredState());
    }

    @Test
    void runningOutIntoAQuestStillRunningIsRefusedAtBoot() {
        OpenQuestsTimeLimitConstraint constraint = decode(OpenQuestsTimeLimitConstraint.CODEC, "{\"Seconds\": 60, \"OnExpire\": \"InProgress\"}");

        assertNotNull(constraint.validate(asset()));
        assertNull(decode(OpenQuestsTimeLimitConstraint.CODEC, "{\"Seconds\": 60}").validate(asset()));
    }

    @Test
    void aTimeLimitOfNothingDoesNotDecode() {
        assertNull(tryDecode(OpenQuestsTimeLimitConstraint.CODEC, "{\"Seconds\": 0}"));
    }

    @Test
    void withinRefusesAQuestThatIsNotCounted() {
        assertNotNull(decode(OpenQuestsWithinConstraint.CODEC, "{\"Seconds\": 10}").validate(asset()));
    }

    @Test
    void withinRefusesHeldQuantities() {
        OpenQuestsWithinConstraint within = decode(OpenQuestsWithinConstraint.CODEC, "{\"Seconds\": 10}");

        assertNotNull(within.validate(decode(OpenQuestsGatherAsset.CODEC, "{\"TargetQuantity\": 5}")));
        assertNotNull(within.validate(new HeldQuantityQuestAsset() {
            @Override
            public AbstractQuestProgression.Builder<?, ?> builder() {
                throw new UnsupportedOperationException();
            }
        }));
    }

    @Test
    void withinAcceptsCountedActions() {
        assertNull(decode(OpenQuestsWithinConstraint.CODEC, "{\"Seconds\": 10}").validate(decode(OpenQuestsCastSpellAsset.CODEC, "{\"TargetQuantity\": 5}")));
    }

    @Test
    void aWithinOfNothingDoesNotDecode() {
        assertNull(tryDecode(OpenQuestsWithinConstraint.CODEC, "{\"Seconds\": 0}"));
    }

    @Test
    void aDeadlineEndsEveryQuestAtTheSameMoment() {
        OpenQuestsDeadlineConstraint constraint = decode(OpenQuestsDeadlineConstraint.CODEC, "{\"At\": \"2026-12-31T23:00:00Z\"}");
        Instant at = Instant.parse("2026-12-31T23:00:00Z");

        assertEquals(at, constraint.getDeadline(questStartedAt(START)));
        assertEquals(at, constraint.getDeadline(questStartedAt(null)));
    }

    @Test
    void nothingIsHandedOutOnceTheDeadlineHasPassed() {
        OpenQuestsDeadlineConstraint constraint = decode(OpenQuestsDeadlineConstraint.CODEC, "{\"At\": \"2026-12-31T23:00:00Z\"}");
        UUID playerId = UUID.randomUUID();

        assertTrue(constraint.allowsAssignment(request(QuestCompletions.NONE, Instant.parse("2026-12-31T22:59:59Z"))));
        assertFalse(constraint.allowsAssignment(request(QuestCompletions.NONE, Instant.parse("2026-12-31T23:00:00Z"))));
    }
}
