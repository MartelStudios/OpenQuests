package com.martelstudios.opendialogues.conditions.impl.time;

import com.martelstudios.opendialogues.CodecJson;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenDialoguesPeriodConditionTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");

    private static final String WINTER = "{\"Repeat\": \"Yearly\", \"From\": \"12-01\", \"To\": \"01-05\"}";

    @Test
    void holdsInsideTheWindow() {
        assertTrue(condition("{\"Period\": " + WINTER + "}").holdsAt(Instant.parse("2026-12-20T12:00:00Z"), PARIS));
    }

    @Test
    void failsOutside() {
        assertFalse(condition("{\"Period\": " + WINTER + "}").holdsAt(Instant.parse("2027-02-01T12:00:00Z"), PARIS));
    }

    @Test
    void notInverts() {
        assertTrue(condition("{\"Not\": true, \"Period\": " + WINTER + "}").holdsAt(Instant.parse("2027-02-01T12:00:00Z"), PARIS));
    }

    private static OpenDialoguesPeriodCondition condition(String json) {
        OpenDialoguesPeriodCondition condition = CodecJson.decode(OpenDialoguesPeriodCondition.CODEC, json);
        assertNotNull(condition);
        return condition;
    }
}
