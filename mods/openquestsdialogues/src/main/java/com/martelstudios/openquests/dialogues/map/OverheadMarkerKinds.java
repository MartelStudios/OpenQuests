package com.martelstudios.openquests.dialogues.map;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Resolves the overhead marker each NPC should show to one player. */
public final class OverheadMarkerKinds {

    /** The quest state shown by a marker. */
    public enum Kind { OFFER, TURN_IN }

    private OverheadMarkerKinds() {
    }

    /** Selects one kind per NPC, giving turn-ins priority over offers. */
    public static Map<UUID, Kind> resolve(Set<UUID> offers, Set<UUID> turnIns) {
        Map<UUID, Kind> kinds = new HashMap<>();
        offers.forEach(npc -> kinds.put(npc, Kind.OFFER));
        turnIns.forEach(npc -> kinds.put(npc, Kind.TURN_IN));
        return Map.copyOf(kinds);
    }
}
