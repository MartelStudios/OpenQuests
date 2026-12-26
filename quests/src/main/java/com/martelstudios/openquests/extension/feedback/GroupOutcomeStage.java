package com.martelstudios.openquests.extension.feedback;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Lets the outcome of a group stand for those of its steps: the ones not over yet are withdrawn when
 * the group ends, and a step ending while its group is announced is left out.
 */
public final class GroupOutcomeStage implements OutcomeStage {

    private record Announced(@Nonnull UUID questId, @Nonnull List<UUID> groups, @Nonnull Submission submission) {}

    private final Map<UUID, List<Announced>> players = new ConcurrentHashMap<>();
    private final OutcomeStage next;
    private final Function<UUID, List<UUID>> groupsOf;

    /**
     * @param next     plays the outcomes that are kept
     * @param groupsOf gives the groups a quest is a step of, at any depth
     */
    public GroupOutcomeStage(@Nonnull OutcomeStage next, @Nonnull Function<UUID, List<UUID>> groupsOf) {
        this.next = next;
        this.groupsOf = groupsOf;
    }

    @Nonnull
    @Override
    public Submission submit(@Nonnull QuestOutcome outcome) {
        UUID questId = outcome.questId();
        List<UUID> groups = groupsOf.apply(questId);
        List<Announced> announced = players.computeIfAbsent(outcome.player().getUuid(), id -> new ArrayList<>());

        synchronized (announced) {
            announced.removeIf(other -> other.submission().isDone());
            if (announced.stream().anyMatch(other -> groups.contains(other.questId()))) return Submission.OVER;

            // The latest first: withdrawing the one on screen lets the next one start
            announced.reversed().stream().filter(other -> other.groups().contains(questId)).forEach(step -> step.submission().withdraw());
            announced.removeIf(other -> other.groups().contains(questId));

            Submission submission = next.submit(outcome);
            announced.add(new Announced(questId, groups, submission));
            return submission;
        }
    }

    /**
     * Drops what is remembered of a player who left.
     */
    public void forget(@Nonnull UUID player) {
        players.remove(player);
    }
}
