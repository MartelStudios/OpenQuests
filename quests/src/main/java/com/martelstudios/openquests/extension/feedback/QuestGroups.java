package com.martelstudios.openquests.extension.feedback;

import com.martelstudios.openquests.core.models.AbstractQuestProgression;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

/**
 * Finds the groups a quest is a step of.
 */
final class QuestGroups {

    private final Function<UUID, AbstractQuestProgression<?>> quests;

    /**
     * @param quests finds a quest in memory, {@code null} for one that is not
     */
    QuestGroups(@Nonnull Function<UUID, AbstractQuestProgression<?>> quests) {
        this.quests = quests;
    }

    /**
     * @return the ids of the groups, the closest first, empty for a quest standing alone.
     */
    @Nonnull
    List<UUID> of(@Nonnull UUID questId) {
        List<UUID> groups = new ArrayList<>();
        AbstractQuestProgression<?> quest = quests.apply(questId);
        while (quest != null && quest.getParentId() != null && !groups.contains(quest.getParentId())) {
            groups.add(quest.getParentId());
            quest = quests.apply(quest.getParentId());
        }
        return groups;
    }
}
