package com.martelstudios.openquests.extension.map;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MapSlotTest {

    private static final UUID PLAYER = UUID.randomUUID();

    private final MapSlot slot = new MapSlot();

    @Test
    void contentTakesTheSlotOfThatPlayerAlone() {
        assertFalse(slot.foreign(PLAYER, true, true));

        assertTrue(slot.isTaken(PLAYER));
        assertFalse(slot.isTaken(UUID.randomUUID()));
    }

    @Test
    void contentAddedWithoutClearingTakesTheSlotToo() {
        slot.foreign(PLAYER, false, true);

        assertTrue(slot.isTaken(PLAYER));
    }

    @Test
    void onlyAClearWithoutContentFreesTheSlot() {
        slot.foreign(PLAYER, true, true);

        assertFalse(slot.foreign(PLAYER, false, false));
        assertTrue(slot.isTaken(PLAYER));
        assertTrue(slot.foreign(PLAYER, true, false));
        assertFalse(slot.isTaken(PLAYER));
    }

    @Test
    void leavingFreesTheSlot() {
        slot.foreign(PLAYER, true, true);
        slot.forget(PLAYER);

        assertFalse(slot.isTaken(PLAYER));
    }
}
