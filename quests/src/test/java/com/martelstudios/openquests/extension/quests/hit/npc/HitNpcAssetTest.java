package com.martelstudios.openquests.extension.quests.hit.npc;

import com.martelstudios.openquests.core.persistence.CodecJson;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HitNpcAssetTest {

    private static OpenQuestsHitNpcAsset asset(String json) {
        OpenQuestsHitNpcAsset asset = CodecJson.decode(OpenQuestsHitNpcAsset.CODEC, json, "asset");
        assertNotNull(asset);
        return asset;
    }

    @Test
    void anAssetWithoutGroupLoads() {
        assertNull(asset("{ \"TargetQuantity\": 1 }").getNpcGroupId());
    }

    @Test
    void byDefaultOnlyLandedHitsCount() {
        OpenQuestsHitNpcAsset asset = asset("{ \"TargetQuantity\": 1 }");

        assertTrue(asset.accepts(HitOutcome.LANDED, null));
        assertFalse(asset.accepts(HitOutcome.BLOCKED, null));
    }

    @Test
    void listedOutcomesCount() {
        OpenQuestsHitNpcAsset asset = asset("{ \"TargetQuantity\": 1, \"Outcomes\": [\"Blocked\"] }");

        assertTrue(asset.accepts(HitOutcome.BLOCKED, null));
        assertFalse(asset.accepts(HitOutcome.LANDED, null));
    }

    @Test
    void emptyHandsFailAWeaponFilter() {
        OpenQuestsHitNpcAsset asset = asset("{ \"TargetQuantity\": 1, \"Weapon\": { \"BlockTag\": \"Sword\" } }");

        assertFalse(asset.accepts(HitOutcome.LANDED, null));
    }
}
