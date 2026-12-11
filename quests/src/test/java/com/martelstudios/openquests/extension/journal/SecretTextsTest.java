package com.martelstudios.openquests.extension.journal;

import com.hypixel.hytale.server.core.Message;
import com.martelstudios.openquests.core.TestQuestAsset;
import com.martelstudios.openquests.core.models.QuestSecret;
import com.martelstudios.openquests.core.models.QuestVisibility;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SecretTextsTest {

    private static final TestQuestAsset ASSET = new TestQuestAsset().titled("real.title").described("real.description", "real.short");

    @Test
    void aSecretSaysNothingOfTheQuest() {
        QuestSecret secret = secret(null);

        assertEquals("openquests.page.secret.title", SecretTexts.title(ASSET, secret).getMessageId());
        assertBlank(SecretTexts.summary(ASSET, secret));
        assertBlank(SecretTexts.description(ASSET, secret));
    }

    @Test
    void aShownPartIsTheRealOne() {
        assertEquals("real.title", SecretTexts.title(ASSET, secret(null, QuestSecret.Part.TITLE)).getMessageId());
        assertEquals("real.short", SecretTexts.summary(ASSET, secret(null, QuestSecret.Part.OBJECTIVES)).getMessageId());
        assertEquals("real.description", SecretTexts.description(ASSET, secret(null, QuestSecret.Part.DESCRIPTION)).getMessageId());
        assertBlank(SecretTexts.description(ASSET, secret(null, QuestSecret.Part.TITLE)));
    }

    @Test
    void theHintIsTheSummary() {
        Message hint = SecretTexts.summary(ASSET, secret("pack.hint"));

        assertEquals("pack.hint", hint.getMessageId());
        assertEquals(0, hint.getChildren().size());
    }

    private static QuestSecret secret(String hint, QuestSecret.Part... show) {
        return new QuestSecret(QuestVisibility.WHEN_STARTED, hint, show);
    }

    private static void assertBlank(Message message) {
        assertNull(message.getMessageId());
        assertEquals("", message.getRawText());
    }
}
