package com.martelstudios.openquests.dialogues.map;

import com.martelstudios.opendialogues.characters.runtime.CharacterPositions;
import com.martelstudios.opendialogues.map.CharacterMapStatus;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QuestOfferMarkersTest {

    private final CharacterPositions.Spot offering = spot();
    private final CharacterPositions.Spot unloaded = spot();
    private final CharacterPositions.Spot silent = spot();
    private final CharacterPositions.Spot chatter = spot();

    private static CharacterPositions.Spot spot() {
        return new CharacterPositions.Spot(UUID.randomUUID(), new Vector3d(), null);
    }

    @Test
    void marksOnlyLoadedNpcsWhoseConversationHandsAQuest() {
        List<UUID> asked = new ArrayList<>();
        Map<UUID, CharacterMapStatus> statuses = QuestOfferMarkers.npcStatuses(
            Map.of("Farmer", List.of(offering, unloaded, silent), "Bard", List.of(chatter)),
            characterId -> characterId.equals("Farmer"),
            npc -> !npc.equals(unloaded.npc()),
            (characterId, spot) -> {
                asked.add(spot.npc());
                return spot != silent;
            });

        assertEquals(Map.of(offering.npc(), new CharacterMapStatus(QuestOfferMarkers.IMAGE, QuestOfferMarkers.PRIORITY, false)), statuses);
        assertEquals(Set.of(offering.npc(), silent.npc()), Set.copyOf(asked));
    }
}
