package com.martelstudios.openquests.extension.quests.reachvalue;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BenchTierSourceTest {

    @Test
    void aWindowCountsOnlyTheTiersItGainsWhileOpen() {
        OpenQuestsBenchTierSource source = new OpenQuestsBenchTierSource();
        Object window = new Object();

        assertEquals(0, source.upgradedTier(window, 2));
        assertEquals(0, source.upgradedTier(window, 2));
        assertEquals(3, source.upgradedTier(window, 3));
    }

    @Test
    void eachOpeningStartsFromTheTierItShows() {
        OpenQuestsBenchTierSource source = new OpenQuestsBenchTierSource();
        source.upgradedTier(new Object(), 1);

        assertEquals(0, source.upgradedTier(new Object(), 3));
    }
}
