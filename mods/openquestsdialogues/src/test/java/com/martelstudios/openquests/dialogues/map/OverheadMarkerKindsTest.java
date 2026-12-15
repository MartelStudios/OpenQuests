package com.martelstudios.openquests.dialogues.map;

import com.martelstudios.openquests.dialogues.map.OverheadMarkerKinds.Kind;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OverheadMarkerKindsTest {

    @Test
    void turnInWinsWhenTheNpcAlsoOffersAQuest() {
        UUID offer = UUID.randomUUID();
        UUID turnIn = UUID.randomUUID();
        UUID both = UUID.randomUUID();

        assertEquals(Map.of(offer, Kind.OFFER, turnIn, Kind.TURN_IN, both, Kind.TURN_IN),
            OverheadMarkerKinds.resolve(Set.of(offer, both), Set.of(turnIn, both)));
    }

    @Test
    void playersCanSeeDifferentMarkersAtTheSameNpc() {
        UUID npc = UUID.randomUUID();

        assertEquals(Map.of(npc, Kind.OFFER), OverheadMarkerKinds.resolve(Set.of(npc), Set.of()));
        assertEquals(Map.of(npc, Kind.TURN_IN), OverheadMarkerKinds.resolve(Set.of(), Set.of(npc)));
        assertEquals(Map.of(), OverheadMarkerKinds.resolve(Set.of(), Set.of()));
    }
}
