package com.martelstudios.openquests.extension.rewards.grantquest;

import com.hypixel.hytale.codec.ExtraInfo;
import com.hypixel.hytale.codec.util.RawJsonReader;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GrantQuestRewardV5Test {

    @Test
    void aV5GrantNamesItsAssignment() {
        String quests = refusal("{\"QuestAssetIds\": [\"Next\"]}");
        String shared = refusal("{\"Shared\": true}");

        assertTrue(quests.contains("GrantQuest.QuestAssetIds is now Assignment"), quests);
        assertTrue(quests.contains("docs/migration-v6.md"), quests);
        assertTrue(shared.contains("GrantQuest.Shared is now the Chain scope"), shared);
    }

    private static String refusal(String json) {
        StringBuilder messages = new StringBuilder();
        Throwable error = assertThrows(Exception.class, () -> {
            try (var reader = RawJsonReader.fromBuffer(json.toCharArray())) {
                OpenQuestsGrantQuestReward.CODEC.decodeJson(reader, new ExtraInfo());
            }
        });
        for (; error != null; error = error.getCause()) messages.append(error.getMessage()).append('\n');
        return messages.toString();
    }
}
