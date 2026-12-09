package com.martelstudios.openquests.extension.quests.loot.npc;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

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
        drop.chance = 0;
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
}
