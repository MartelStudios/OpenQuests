package com.martelstudios.openquests.dialogues.conditions;

import com.martelstudios.openquests.dialogues.conditions.OpenDialoguesDeliveryCondition.Carried;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
}
