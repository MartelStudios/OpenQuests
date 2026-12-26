package com.martelstudios.openquests.extension.feedback;

import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.extension.quests.composite.CompositeQuestProgression;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QuestGroupsTest {

    private final Map<UUID, AbstractQuestProgression<?>> loaded = new HashMap<>();
    private final QuestGroups groups = new QuestGroups(loaded::get);

    private final CompositeQuestProgression tree = new CompositeQuestProgression() {};
    private final CompositeQuestProgression branch = new CompositeQuestProgression() {};
    private final CompositeQuestProgression leaf = new CompositeQuestProgression() {};

    QuestGroupsTest() {
        tree.adopt(branch);
        branch.adopt(leaf);
        List.of(tree, branch, leaf).forEach(quest -> loaded.put(quest.getId(), quest));
    }

    @Test
    void listsEveryGroupFromTheClosest() {
        assertEquals(List.of(branch.getId(), tree.getId()), groups.of(leaf.getId()));
        assertEquals(List.of(), groups.of(tree.getId()));
    }

    @Test
    void stillNamesAGroupThatLeftMemory() {
        loaded.remove(branch.getId());

        assertEquals(List.of(branch.getId()), groups.of(leaf.getId()));
        assertEquals(List.of(), groups.of(UUID.randomUUID()));
    }
}
