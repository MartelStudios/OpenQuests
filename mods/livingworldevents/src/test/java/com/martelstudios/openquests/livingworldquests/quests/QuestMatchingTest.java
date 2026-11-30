package com.martelstudios.openquests.livingworldquests.quests;

import com.hypixel.hytale.codec.ExtraInfo;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.util.RawJsonReader;
import com.martelstudios.openquests.livingworldquests.quests.playeraction.LivingWorldQuestsPlayerActionQuestAsset;
import com.martelstudios.openquests.livingworldquests.quests.playeraction.PlayerActionQuestProgression;
import com.martelstudios.openquests.livingworldquests.quests.rewardspaid.LivingWorldQuestsRewardsPaidQuestAsset;
import com.martelstudios.openquests.livingworldquests.quests.rewardspaid.RewardsPaidQuestProgression;
import com.martelstudios.openquests.livingworldquests.quests.runended.LivingWorldQuestsRunEndedQuestAsset;
import com.martelstudios.openquests.livingworldquests.quests.runended.RunEndedQuestProgression;
import com.martelstudios.openquests.livingworldquests.quests.runjoined.LivingWorldQuestsRunJoinedQuestAsset;
import com.martelstudios.openquests.livingworldquests.quests.runjoined.RunJoinedQuestProgression;
import com.martelstudios.openquests.livingworldquests.quests.runstep.LivingWorldQuestsRunStepQuestAsset;
import com.martelstudios.openquests.livingworldquests.quests.runstep.RunStepQuestProgression;
import com.martelstudios.openquests.livingworldquests.run.PlayerAction;
import com.martelstudios.openquests.livingworldquests.run.PlayerActionKind;
import com.martelstudios.openquests.livingworldquests.run.RewardItem;
import com.martelstudios.openquests.livingworldquests.run.RewardShare;
import com.martelstudios.openquests.livingworldquests.run.RunEnding;
import com.martelstudios.openquests.livingworldquests.run.RunJoin;
import com.martelstudios.openquests.livingworldquests.run.RunOutcome;
import com.martelstudios.openquests.livingworldquests.run.RunSnapshot;
import com.martelstudios.openquests.livingworldquests.run.RunStep;
import com.martelstudios.openquests.livingworldquests.run.RunStepReached;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestMatchingTest {

    private final UUID player = UUID.randomUUID();
    private final RunSnapshot matching = run("test_event");
    private final RunSnapshot other = run("other_event");

    @Test
    void runEndedMatchesEventEndingResultAndStage() throws IOException {
        var asset = decode(LivingWorldQuestsRunEndedQuestAsset.CODEC,
            """
            {"Event":"TEST_EVENT", "Endings":["Success"], "Results":["won"], "MinStage":3}
            """);
        var quest = new RunEndedQuestProgression() {
            /** Supplies the decoded asset without a running asset store. */
            @Override
            public LivingWorldQuestsRunEndedQuestAsset getAsset() {
                return asset;
            }
        };

        assertTrue(quest.accepts(outcome(matching, RunEnding.SUCCESS, "WON", 3)));
        assertFalse(quest.accepts(outcome(other, RunEnding.SUCCESS, "won", 3)));
        assertFalse(quest.accepts(outcome(matching, RunEnding.FAILED, "won", 3)));
        assertFalse(quest.accepts(new RunOutcome(matching, Optional.empty(), "unknown", "won", 3)));
        assertFalse(quest.accepts(outcome(matching, RunEnding.SUCCESS, "lost", 3)));
        assertFalse(quest.accepts(outcome(matching, RunEnding.SUCCESS, "won", 2)));
    }

    @Test
    void runEndedWithoutFiltersAcceptsAnyEndingResultAndStage() throws IOException {
        var asset = decode(LivingWorldQuestsRunEndedQuestAsset.CODEC, "{}");
        var quest = new RunEndedQuestProgression() {
            /** Supplies the decoded asset without a running asset store. */
            @Override
            public LivingWorldQuestsRunEndedQuestAsset getAsset() {
                return asset;
            }
        };

        assertTrue(quest.accepts(outcome(matching, RunEnding.IGNORED, null, 0)));
        assertTrue(quest.accepts(new RunOutcome(matching, Optional.empty(), "unknown", "won", 5)));
    }

    @Test
    void playerActionWithoutKindAcceptsAnyAction() throws IOException {
        var asset = decode(LivingWorldQuestsPlayerActionQuestAsset.CODEC, "{}");
        var quest = new PlayerActionQuestProgression() {
            /** Supplies the decoded asset without a running asset store. */
            @Override
            public LivingWorldQuestsPlayerActionQuestAsset getAsset() {
                return asset;
            }
        };

        assertTrue(quest.accepts(action(matching, PlayerActionKind.SUPPLY_TAKEN)));
    }

    @Test
    void rewardsPaidWithoutSourceAcceptsAnyPayout() throws IOException {
        var asset = decode(LivingWorldQuestsRewardsPaidQuestAsset.CODEC, "{}");
        var quest = new RewardsPaidQuestProgression() {
            /** Supplies the decoded asset without a running asset store. */
            @Override
            public LivingWorldQuestsRewardsPaidQuestAsset getAsset() {
                return asset;
            }
        };

        assertTrue(quest.accepts(reward(matching, "owed", "Test_Item")));
    }

    @Test
    void runStepMatchesEventAndMilestoneValue() throws IOException {
        var asset = decode(LivingWorldQuestsRunStepQuestAsset.CODEC,
            """
            {"Event":"TEST_EVENT", "Step":"WaveSurvived", "MinValue":4}
            """);
        var quest = new RunStepQuestProgression() {
            /** Supplies the decoded asset without a running asset store. */
            @Override
            public LivingWorldQuestsRunStepQuestAsset getAsset() {
                return asset;
            }
        };

        assertTrue(quest.accepts(wave(matching, "4")));
        assertFalse(quest.accepts(wave(other, "4")));
        assertFalse(quest.accepts(wave(matching, "3")));
    }

    @Test
    void playerActionMatchesEventAndActionKind() throws IOException {
        var asset = decode(LivingWorldQuestsPlayerActionQuestAsset.CODEC,
            """
            {"Event":"TEST_EVENT", "Action":"PointSealed"}
            """);
        var quest = new PlayerActionQuestProgression() {
            /** Supplies the decoded asset without a running asset store. */
            @Override
            public LivingWorldQuestsPlayerActionQuestAsset getAsset() {
                return asset;
            }
        };

        assertTrue(quest.accepts(action(matching, PlayerActionKind.POINT_SEALED)));
        assertFalse(quest.accepts(action(other, PlayerActionKind.POINT_SEALED)));
        assertFalse(quest.accepts(action(matching, PlayerActionKind.SUPPLY_TAKEN)));
    }

    @Test
    void runJoinedMatchesOnlyTheSelectedEvent() throws IOException {
        var asset = decode(LivingWorldQuestsRunJoinedQuestAsset.CODEC, "{\"Event\":\"TEST_EVENT\"}");
        var quest = new RunJoinedQuestProgression() {
            /** Supplies the decoded asset without a running asset store. */
            @Override
            public LivingWorldQuestsRunJoinedQuestAsset getAsset() {
                return asset;
            }
        };

        assertTrue(quest.accepts(new RunJoin(matching, player)));
        assertFalse(quest.accepts(new RunJoin(other, player)));
    }

    @Test
    void rewardsPaidMatchesEventSourceAndItem() throws IOException {
        var asset = decode(LivingWorldQuestsRewardsPaidQuestAsset.CODEC,
            """
            {"Event":"TEST_EVENT", "Source":"won", "Item":"Test_Item"}
            """);
        var quest = new RewardsPaidQuestProgression() {
            /** Supplies the decoded asset without a running asset store. */
            @Override
            public LivingWorldQuestsRewardsPaidQuestAsset getAsset() {
                return asset;
            }
        };

        assertTrue(quest.accepts(reward(matching, "WON", "test_item")));
        assertFalse(quest.accepts(reward(other, "won", "Test_Item")));
        assertFalse(quest.accepts(reward(matching, "owed", "Test_Item")));
        assertFalse(quest.accepts(reward(matching, "won", "Other_Item")));
    }

    private RunSnapshot run(String event) {
        return new RunSnapshot("Arena", event, "Test Event", 42, "running", 0, null,
            List.of(player), Map.of(), null);
    }

    private RunOutcome outcome(RunSnapshot run, RunEnding ending, String result, int stage) {
        return new RunOutcome(run, Optional.of(ending), ending.name(), result, stage);
    }

    private RunStepReached wave(RunSnapshot run, String value) {
        return new RunStepReached(run, RunStep.WAVE_SURVIVED, null, value, null);
    }

    private PlayerAction action(RunSnapshot run, PlayerActionKind action) {
        return new PlayerAction(run, action, player, Map.of());
    }

    private RewardShare reward(RunSnapshot run, String source, String item) {
        return new RewardShare(run.world(), run.eventId(), source, player, List.of(new RewardItem(item, 1)));
    }

    private static <T> T decode(BuilderCodec<T> codec, String json) throws IOException {
        try (var reader = RawJsonReader.fromBuffer(json.toCharArray())) {
            return codec.decodeJson(reader, new ExtraInfo());
        }
    }
}
