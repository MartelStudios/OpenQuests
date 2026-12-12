package com.martelstudios.openquests.core.models;

import com.hypixel.hytale.codec.ExtraInfo;
import com.hypixel.hytale.codec.util.RawJsonReader;
import com.martelstudios.openquests.core.persistence.CodecJson;
import org.bson.BsonString;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class QuestVisibilityCodecTest {

    @Test
    void everyShortFormStillDecodes() throws IOException {
        Map<String, QuestVisibility> names = Map.of("Always", QuestVisibility.ALWAYS, "WhenNext", QuestVisibility.WHEN_NEXT, "WhenStarted", QuestVisibility.WHEN_STARTED,
                                                    "WhenProgressed", QuestVisibility.WHEN_PROGRESSED, "WhenCompleted", QuestVisibility.WHEN_COMPLETED,
                                                    "WhenSuccessful", QuestVisibility.WHEN_SUCCESSFUL, "Never", QuestVisibility.NEVER);

        for (Map.Entry<String, QuestVisibility> name : names.entrySet()) {
            assertSame(name.getValue(), decode("\"" + name.getKey() + "\""), name.getKey());
            assertSame(name.getValue(), QuestVisibility.CODEC.decode(new BsonString(name.getKey()), ExtraInfo.THREAD_LOCAL.get()), name.getKey());
        }
    }

    @Test
    void aBuiltInEncodesAsItsName() {
        assertEquals(new BsonString("WhenStarted"), QuestVisibility.CODEC.encode(QuestVisibility.WHEN_STARTED, ExtraInfo.THREAD_LOCAL.get()));
    }

    @Test
    void anUnknownNameDoesNotDecode() {
        assertThrows(RuntimeException.class, () -> decode("\"Sometimes\""));
    }

    @Test
    void aFieldWithTheShortFormLoads() {
        QuestSecret secret = CodecJson.decode(QuestSecret.CODEC, "{\"Until\": \"Never\"}", "secret");

        assertNotNull(secret);
        assertSame(QuestVisibility.NEVER, secret.getUntil());
    }

    private static QuestVisibility decode(String json) throws IOException {
        try (RawJsonReader reader = RawJsonReader.fromBuffer(json.toCharArray())) {
            return QuestVisibility.CODEC.decodeJson(reader, ExtraInfo.THREAD_LOCAL.get());
        }
    }
}
