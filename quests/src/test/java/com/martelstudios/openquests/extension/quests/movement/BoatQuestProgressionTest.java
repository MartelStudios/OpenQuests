package com.martelstudios.openquests.extension.quests.movement;

import com.hypixel.hytale.protocol.MovementStates;
import com.martelstudios.openquests.core.persistence.CodecJson;
import com.martelstudios.openquests.extension.quests.playertick.BoatSeat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BoatQuestProgressionTest {

    @Test
    void rowingOnlyCountsForWhoeverDrives() {
        assertEquals(0, sampleRow(BoatSeat.NONE));
        assertEquals(2, sampleRow(BoatSeat.DRIVER));
        assertEquals(0, sampleRow(BoatSeat.PASSENGER));
    }

    @Test
    void sailingCountsInEitherSeat() {
        assertEquals(0, sampleSail(BoatSeat.NONE));
        assertEquals(2, sampleSail(BoatSeat.DRIVER));
        assertEquals(2, sampleSail(BoatSeat.PASSENGER));
    }

    @Test
    void runningNeverCountsAboard() {
        assertEquals(2, sampleRun(BoatSeat.NONE));
        assertEquals(0, sampleRun(BoatSeat.DRIVER));
        assertEquals(0, sampleRun(BoatSeat.PASSENGER));
    }

    private static int sampleRow(BoatSeat seat) {
        OpenQuestsRowAsset asset = CodecJson.decode(OpenQuestsRowAsset.CODEC, "{ \"TargetQuantity\": 100 }", "asset");
        return new RowQuestProgression() {
            @Override
            public OpenQuestsRowAsset getAsset() {
                return asset;
            }
        }.accumulate(running(), 2, 0.05, seat);
    }

    private static int sampleSail(BoatSeat seat) {
        OpenQuestsSailAsset asset = CodecJson.decode(OpenQuestsSailAsset.CODEC, "{ \"TargetQuantity\": 100 }", "asset");
        return new SailQuestProgression() {
            @Override
            public OpenQuestsSailAsset getAsset() {
                return asset;
            }
        }.accumulate(running(), 2, 0.05, seat);
    }

    private static int sampleRun(BoatSeat seat) {
        OpenQuestsRunAsset asset = CodecJson.decode(OpenQuestsRunAsset.CODEC, "{ \"TargetQuantity\": 100 }", "asset");
        return new RunQuestProgression() {
            @Override
            public OpenQuestsRunAsset getAsset() {
                return asset;
            }
        }.accumulate(running(), 2, 0.05, seat);
    }

    private static MovementStates running() {
        MovementStates states = new MovementStates();
        states.running = true;
        states.onGround = true;
        return states;
    }
}
