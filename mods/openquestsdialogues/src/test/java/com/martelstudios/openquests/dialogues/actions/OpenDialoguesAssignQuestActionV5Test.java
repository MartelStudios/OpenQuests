package com.martelstudios.openquests.dialogues.actions;

import com.hypixel.hytale.codec.ExtraInfo;
import com.hypixel.hytale.codec.util.RawJsonReader;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenDialoguesAssignQuestActionV5Test {

    @Test
    void aV5AnswerNamesItsAssignment() {
        StringBuilder messages = new StringBuilder();
        Throwable error = assertThrows(Exception.class, () -> {
            try (var reader = RawJsonReader.fromBuffer("{\"Quest\": \"ElderPotion\"}".toCharArray())) {
                OpenDialoguesAssignQuestAction.CODEC.decodeJson(reader, new ExtraInfo());
            }
        });
        for (; error != null; error = error.getCause()) messages.append(error.getMessage()).append('\n');

        assertTrue(messages.toString().contains("AssignQuest.Quest is now Assignment (an OnDemand assignment): see docs/migration-v6.md"), messages.toString());
    }
}
