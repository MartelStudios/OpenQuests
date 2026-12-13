package com.martelstudios.openquests.dialogues.conditions;

import com.martelstudios.openquests.dialogues.conditions.OpenDialoguesDeliveryCondition.Carried;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenDialoguesDeliveryConditionTest {

    @Test
    void everything_missing_carried_is_all() {
        assertEquals(Carried.All, OpenDialoguesDeliveryCondition.classify(new int[]{1, 2}, new int[]{1, 2}));
    }

    @Test
    void part_of_it_carried_is_some() {
        assertEquals(Carried.Some, OpenDialoguesDeliveryCondition.classify(new int[]{1, 0}, new int[]{1, 2}));
    }

    @Test
    void nothing_carried_is_none() {
        assertEquals(Carried.None, OpenDialoguesDeliveryCondition.classify(new int[]{0, 0}, new int[]{1, 2}));
    }

    @Test
    void any_accepts_all_or_some_but_not_none() {
        assertTrue(Carried.Any.accepts(Carried.All));
        assertTrue(Carried.Any.accepts(Carried.Some));
        assertFalse(Carried.Any.accepts(Carried.None));
    }

    @Test
    void some_does_not_accept_all() {
        assertFalse(Carried.Some.accepts(Carried.All));
    }
}
