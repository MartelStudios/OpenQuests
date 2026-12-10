package com.martelstudios.openquests.extension.quests.stat;

import com.hypixel.hytale.protocol.EntityStatAddUpdate;
import com.hypixel.hytale.protocol.EntityStatInitUpdate;
import com.hypixel.hytale.protocol.EntityStatMinUpdate;
import com.hypixel.hytale.protocol.EntityStatPutModifierUpdate;
import com.hypixel.hytale.protocol.EntityStatRemoveModifierUpdate;
import com.hypixel.hytale.protocol.EntityStatResetUpdate;
import com.hypixel.hytale.protocol.EntityStatSetUpdate;
import com.hypixel.hytale.protocol.EntityStatUpdate;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StatLossTest {

    @Test
    void aFallCounts() {
        assertEquals(5.5, StatLoss.measure(List.of(new EntityStatAddUpdate()), values(10, 4.5f, 0)), 1e-6);
    }

    @Test
    void aRiseCountsNothing() {
        assertEquals(0, StatLoss.measure(List.of(new EntityStatAddUpdate()), values(4, 10, 0)), 1e-6);
    }

    @Test
    void aSetToZeroCountsWhatWasLeft() {
        assertEquals(68, StatLoss.measure(List.of(new EntityStatSetUpdate()), values(68, 0, 0)), 1e-6);
    }

    @Test
    void resetsAndMaximumChangesCountNothing() {
        for (EntityStatUpdate update : List.of(new EntityStatResetUpdate(), new EntityStatInitUpdate(), new EntityStatPutModifierUpdate(), new EntityStatRemoveModifierUpdate())) {
            assertEquals(0, StatLoss.measure(List.of(update), values(100, 0, 0)), 1e-6, update.getClass().getSimpleName());
        }
    }

    @Test
    void entriesAddUp() {
        assertEquals(7, StatLoss.measure(List.of(new EntityStatAddUpdate(), new EntityStatMinUpdate(), new EntityStatAddUpdate()), values(10, 6, 0, 6, 9, 0, 9, 6, 0)), 1e-6);
    }

    @Test
    void noLogIsNoLoss() {
        assertEquals(0, StatLoss.measure(null, null), 1e-6);
    }

    private static FloatArrayList values(float... values) {
        return new FloatArrayList(values);
    }
}
