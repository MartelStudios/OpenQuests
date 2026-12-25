package com.martelstudios.openmenu.domain;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TabLoopTest {

    private static final List<String> TABS = List.of("a", "b", "c", "d", "e", "f");

    @Test
    void neverShowsATabTwice() {
        assertEquals(Arrays.asList(null, null, "a", null, null), TabLoop.around(TABS.subList(0, 1), "a"));
        assertEquals(Arrays.asList(null, null, "b", "a", null), TabLoop.around(TABS.subList(0, 2), "b"));
        assertEquals(Arrays.asList(null, "c", "a", "b", null), TabLoop.around(TABS.subList(0, 3), "a"));
        assertEquals(Arrays.asList(null, "d", "a", "b", "c"), TabLoop.around(TABS.subList(0, 4), "a"));
        assertEquals(List.of("d", "e", "a", "b", "c"), TabLoop.around(TABS.subList(0, 5), "a"));
    }

    @Test
    void clickingTheNextTabGoesAllTheWayRound() {
        String open = "a";
        for (String expected : List.of("b", "c", "d", "e", "f", "a")) {
            open = TabLoop.around(TABS, open).get(3);
            assertEquals(expected, open);
        }
    }

    @Test
    void refusesATabOutsideTheRing() {
        assertThrows(IllegalArgumentException.class, () -> TabLoop.around(TABS, "z"));
    }
}
