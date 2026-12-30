package com.martelstudios.openquests.extension.quests.loot.npc;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// The group needs the asset store, absent from unit tests, so the numbers are checked on their own
class LootNpcDropTest {

    @Test
    void defaultsApply() {
        OpenQuestsLootNpcDrop drop = new OpenQuestsLootNpcDrop();

        assertEquals(1.0, drop.getChance());
        assertEquals(1, drop.getMin());
        assertEquals(1, drop.getMax());
        assertNull(drop.getGuaranteedAfter());
        assertNull(drop.problem());
    }

    @Test
    void rejectsChanceOutOfRange() {
        OpenQuestsLootNpcDrop drop = new OpenQuestsLootNpcDrop();
        drop.chance = 0.0;
        assertNotNull(drop.problem());

        drop.chance = 1.5;
        assertNotNull(drop.problem());
    }

    @Test
    void rejectsMinAboveMax() {
        OpenQuestsLootNpcDrop drop = new OpenQuestsLootNpcDrop();
        drop.min = 3;
        drop.max = 2;

        assertNotNull(drop.problem());
    }

    @Test
    void rejectsMinBelowOne() {
        OpenQuestsLootNpcDrop drop = new OpenQuestsLootNpcDrop();
        drop.min = 0;

        assertNotNull(drop.problem());
    }

    @Test
    void rejectsGuaranteeBelowOne() {
        OpenQuestsLootNpcDrop drop = new OpenQuestsLootNpcDrop();
        drop.guaranteedAfter = 0;

        assertNotNull(drop.problem());
    }

    @Test
    void aNativeSourceAddsNothingUnlessAsked() {
        OpenQuestsLootNpcDrop drop = new OpenQuestsLootNpcDrop();
        drop.countsNative = true;

        assertEquals(0.0, drop.getChance());
        assertFalse(drop.rolls());
        assertNull(drop.problem());
    }

    @Test
    void aNativeSourceAcceptsAnExplicitZeroChance() {
        OpenQuestsLootNpcDrop drop = new OpenQuestsLootNpcDrop();
        drop.countsNative = true;
        drop.chance = 0.0;

        assertNull(drop.problem());
    }

    @Test
    void aNativeSourceRollsOnTopWithAChance() {
        OpenQuestsLootNpcDrop drop = new OpenQuestsLootNpcDrop();
        drop.countsNative = true;
        drop.chance = 0.3;

        assertEquals(0.3, drop.getChance());
        assertTrue(drop.rolls());
    }

    @Test
    void aNativeSourceRollsForAGuaranteeAlone() {
        OpenQuestsLootNpcDrop drop = new OpenQuestsLootNpcDrop();
        drop.countsNative = true;
        drop.guaranteedAfter = 4;

        assertTrue(drop.rolls());
    }
}
