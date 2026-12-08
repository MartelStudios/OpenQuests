package com.martelstudios.openquests.core.persistence;

import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.AssignmentRecord;
import com.martelstudios.openquests.core.models.QuestOrigin;
import com.martelstudios.openquests.core.persistence.migration.V6OccasionKeys;

import javax.annotation.Nonnull;
import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * A v5 save written through any backend: records and quest origins under every v5 key, with the
 * v6 key each one should read once migrated.
 */
final class V5Saves {
    static final String HOLDER = "universe";
    static final UUID PLAYER = UUID.randomUUID();

    /** The assignments also held in the player's record: a connect {@code once}, a world entry and a removed pack. */
    static final List<String> PLAYER_RECORDS = List.of("welcome", "lair", "gone");

    /** Assignment id to its v6 source type; {@code gone} is a removed pack. */
    static final V6OccasionKeys KEYS = new V6OccasionKeys(id -> Optional.ofNullable(Map.of(
            "welcome", "Connect", "arrival", "EnterWorld", "lair", "EnterWorld",
            "weekly", "Schedule", "boss", "LweEvent").get(id)));

    final String world = "world:" + UUID.randomUUID();

    /** Assignment id to {stored v5 key, expected v6 key}. */
    final Map<String, String[]> expected = new LinkedHashMap<>();

    final Map<String, UUID> quests = new LinkedHashMap<>();

    V5Saves() {
        expected.put("welcome", new String[] {"once", "connect"});
        expected.put("arrival", new String[] {"once", "enter"});
        expected.put("lair", new String[] {world, "enter@" + world});
        expected.put("weekly", new String[] {"period:2026-10-10T18:00:00Z", "period:2026-10-10T18:00:00Z"});
        expected.put("boss", new String[] {"event:boss", "event:boss"});
        expected.put("gone", new String[] {"once", "once"});
    }

    /** Writes one record and one quest per assignment under its v5 key. */
    V5Saves write(@Nonnull QuestStorage storage) {
        expected.forEach((assignmentId, keys) -> {
            storage.claimAssignment(HOLDER, assignmentId, "Q" + assignmentId, null, new AssignmentRecord(1, 1790476800000L, keys[0]));

            TestQuestProgression quest = AbstractQuestProgression.Builder.of(new TestQuestProgression(), "Q" + assignmentId)
                                                                         .origin(new QuestOrigin(assignmentId, "Q" + assignmentId, keys[0]))
                                                                         .build();
            quest.onRegistered(Instant.now());
            storage.writeProgressions(List.of(quest));
            quests.put(assignmentId, quest.getId());
        });
        // A Player scope keeps its records in the player's own record
        Map<String, Map<String, AssignmentRecord>> held = new HashMap<>();
        PLAYER_RECORDS.forEach(assignmentId -> held.put(assignmentId, Map.of("Q" + assignmentId, new AssignmentRecord(1, 1790476800000L, expected.get(assignmentId)[0]))));
        storage.savePlayer(PLAYER, new PlayerQuestRecord(Set.of(), held, Set.of(), Map.of(), Map.of()), List.of(), true);
        return this;
    }

    /** Checks every record and origin reads the key at that index: 0 for v5, 1 for v6. */
    void assertKeys(@Nonnull QuestStorage storage, int index) {
        expected.forEach((assignmentId, keys) -> {
            assertEquals(keys[index], storage.loadAssignments(HOLDER).get(assignmentId, "Q" + assignmentId).getOccasion(), assignmentId);

            AbstractQuestProgression<?> quest = storage.loadProgression(quests.get(assignmentId));
            assertNotNull(quest, assignmentId);
            assertEquals(keys[index], quest.getOrigin().getOccasion(), assignmentId);
        });
        Map<String, Map<String, AssignmentRecord>> held = storage.loadPlayer(PLAYER).getAssignments();
        PLAYER_RECORDS.forEach(assignmentId -> assertEquals(expected.get(assignmentId)[index], held.get(assignmentId).get("Q" + assignmentId).getOccasion(), "player " + assignmentId));
    }
}
