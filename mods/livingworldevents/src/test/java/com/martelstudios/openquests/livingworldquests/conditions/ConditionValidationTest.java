package com.martelstudios.openquests.livingworldquests.conditions;

import com.hypixel.hytale.codec.ExtraInfo;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.codec.util.RawJsonReader;
import com.martelstudios.opendialogues.conditions.DialogueCondition;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class ConditionValidationTest {

    @Test
    void runActiveNeedsAStepForItsFilters() throws IOException {
        var codec = LivingWorldQuestsRunActiveCondition.CODEC;
        assertNull(problem(codec, "{\"Event\":\"horde\",\"Step\":\"BossDead\",\"Boss\":\"warlord\",\"MinValue\":1}"));
        assertNotNull(problem(codec, "{\"MinValue\":4}"));
        assertNotNull(problem(codec, "{\"Step\":\"WaveSurvived\",\"Boss\":\"warlord\"}"));
    }

    @Test
    void forecastNeedsAnEventAndAChanceInRange() throws IOException {
        var codec = LivingWorldQuestsForecastCondition.CODEC;
        assertNull(problem(codec, "{\"Event\":\"blood_moon\",\"Kinds\":[\"Chance\",\"NotByItself\"],\"MinChance\":0.5}"));
        assertNotNull(problem(codec, "{\"Kinds\":[\"Called\"]}"));
        assertNotNull(problem(codec, "{\"Event\":\"blood_moon\",\"MinChance\":1.5}"));
    }

    @Test
    void eventEnabledNeedsAnEvent() throws IOException {
        var codec = LivingWorldQuestsEventEnabledCondition.CODEC;
        assertNull(problem(codec, "{\"Event\":\"horde\"}"));
        assertNotNull(problem(codec, "{}"));
    }

    private static <T extends DialogueCondition> String problem(BuilderCodec<T> codec, String json) throws IOException {
        try (var reader = RawJsonReader.fromBuffer(json.toCharArray())) {
            return codec.decodeJson(reader, new ExtraInfo()).validate(id -> null);
        }
    }
}
