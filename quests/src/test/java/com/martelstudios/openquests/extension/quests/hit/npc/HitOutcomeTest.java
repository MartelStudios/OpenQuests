package com.martelstudios.openquests.extension.quests.hit.npc;

import com.hypixel.hytale.server.core.modules.entity.damage.Damage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class HitOutcomeTest {

    private static Damage hit(float amount, boolean blocked) {
        Damage damage = new Damage(Damage.NULL_SOURCE, 0, amount);
        if (blocked) damage.putMetaObject(Damage.BLOCKED, true);
        return damage;
    }

    @Test
    void aBlockedHitIsBlockedEvenWithoutDamage() {
        assertEquals(HitOutcome.BLOCKED, HitOutcome.of(hit(0, true)));
    }

    @Test
    void aPartlyBlockedHitIsBlocked() {
        assertEquals(HitOutcome.BLOCKED, HitOutcome.of(hit(3, true)));
    }

    @Test
    void aDamagingHitLands() {
        assertEquals(HitOutcome.LANDED, HitOutcome.of(hit(5, false)));
    }

    @Test
    void anEffectTickIsNotAHit() {
        Damage poison = new Damage(new Damage.EntityEffectSource(null, null), 0, 5);

        assertNull(HitOutcome.of(poison));
    }

    @Test
    void aHarmlessHitIsNothing() {
        assertNull(HitOutcome.of(hit(0, false)));
    }
}
