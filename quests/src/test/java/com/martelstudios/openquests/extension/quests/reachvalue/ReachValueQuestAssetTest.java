package com.martelstudios.openquests.extension.quests.reachvalue;

import com.martelstudios.openquests.core.persistence.CodecJson;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReachValueQuestAssetTest {

    @BeforeAll
    static void registerSources() {
        ReachValueFeature.registerSources();
    }

    @Test
    void aGameFlagSourceReachesLevelOneByDefault() {
        OpenQuestsReachValueAsset asset = decode("\"Source\": { \"Type\": \"GameFlag\", \"Flag\": \"goblin_lab_power\" }");

        assertNotNull(asset);
        assertEquals(1, asset.getTargetQuantity());
        assertFalse(asset.isRelative());
        assertEquals("goblin_lab_power", assertInstanceOf(OpenQuestsGameFlagSource.class, asset.getSource()).getFlag());
    }

    @Test
    void aMemoriesSourceReadsItsMeasure() {
        OpenQuestsReachValueAsset asset = decode("\"Source\": { \"Type\": \"Memories\", \"Measure\": \"Found\" }, \"TargetQuantity\": 5, \"Relative\": true");

        assertNotNull(asset);
        assertEquals(5, asset.getTargetQuantity());
        assertTrue(asset.isRelative());
        assertEquals(OpenQuestsMemoriesSource.Measure.FOUND, assertInstanceOf(OpenQuestsMemoriesSource.class, asset.getSource()).getMeasure());
    }

    @Test
    void aBenchTierSourceReadsItsBench() {
        OpenQuestsReachValueAsset asset = decode("\"Source\": { \"Type\": \"BenchTier\", \"Bench\": \"Fishing_Bench\" }, \"TargetQuantity\": 2");

        assertNotNull(asset);
        assertEquals(2, asset.getTargetQuantity());
        assertEquals("Fishing_Bench", assertInstanceOf(OpenQuestsBenchTierSource.class, asset.getSource()).getBench());
    }

    @Test
    void aBenchTierSourceNeedsItsBench() {
        assertNull(decode("\"Source\": { \"Type\": \"BenchTier\" }"));
    }

    @Test
    void aSourceIsRequired() {
        assertNull(decode("\"TargetQuantity\": 1"));
    }

    @Test
    void aGameFlagSourceNeedsItsFlag() {
        assertNull(decode("\"Source\": { \"Type\": \"GameFlag\" }"));
    }

    private static OpenQuestsReachValueAsset decode(String fields) {
        return CodecJson.decode(OpenQuestsReachValueAsset.CODEC, "{ " + fields + " }", "quest");
    }
}
