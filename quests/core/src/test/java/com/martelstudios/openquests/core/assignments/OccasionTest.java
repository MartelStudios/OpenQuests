package com.martelstudios.openquests.core.assignments;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OccasionTest {

    private static final UUID WORLD_ID = UUID.randomUUID();

    @Test
    void connectKeyIsTheSameForEveryHolder() {
        // Keying an occasion never reads the player's components, so none are needed here
        var occasion = Occasion.of(Occasion.CONNECT).concerning(UUID.randomUUID(), null);

        assertEquals("connect", occasion.keyFor(true));
        assertEquals("connect", occasion.keyFor(false));
    }

    @Test
    void enterKeyCarriesTheWorldOnlyForAMovingHolder() {
        assertEquals("enter@world:" + WORLD_ID, Occasion.key(Occasion.ENTER, WORLD_ID, true));
        assertEquals("enter", Occasion.key(Occasion.ENTER, WORLD_ID, false));
        assertEquals("enter", Occasion.of(Occasion.ENTER).keyFor(true));
    }

    @Test
    void anyOtherIdentityIgnoresThePlace() {
        assertEquals("period:2026-10-10T18:00:00Z", Occasion.key("period:2026-10-10T18:00:00Z", WORLD_ID, true));
    }

    @Test
    void pushedOccasionIsSpelledAsAnEvent() {
        assertEquals("event:lwe:42", Occasion.pushed("lwe:42").keyFor(true));
    }
}
