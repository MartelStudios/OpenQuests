package com.martelstudios.openquests.livingworldquests.constraints;

import com.hypixel.hytale.logger.HytaleLogger;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.QuestOperation;
import com.martelstudios.openquests.core.models.QuestState;
import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.core.utils.Players;
import com.martelstudios.openquests.core.visitors.SetStateVisitor;
import com.martelstudios.openquests.livingworldquests.lwe.LweSource;
import com.martelstudios.openquests.livingworldquests.run.EndedRuns;
import com.martelstudios.openquests.livingworldquests.run.RunCloseListener;
import com.martelstudios.openquests.livingworldquests.run.RunOutcome;
import com.martelstudios.openquests.livingworldquests.run.RunSnapshot;
import com.martelstudios.openquests.livingworldquests.run.SettlingRuns;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** Settles incomplete quests after final credit and when their run cannot be restored. */
public final class RunQuestEnder implements RunCloseListener {

    private static final HytaleLogger LOGGER = HytaleLogger.forEnclosingClass();

    private final QuestProgressionService progression;
    private final Players players;
    private final LweSource source;
    private final SettlingRuns settling;
    private final EndedRuns ended;
    private final Executor settlement;
    private final Set<UUID> replaying = ConcurrentHashMap.newKeySet();

    /** Keeps quest scans and resulting writes outside LWE's tick. */
    public RunQuestEnder(QuestProgressionService progression, Players players, LweSource source, SettlingRuns settling,
                         EndedRuns ended, Executor settlement) {
        this.progression = progression;
        this.players = players;
        this.source = source;
        this.settling = settling;
        this.ended = ended;
        this.settlement = settlement;
    }

    /** Records the ending for absent participants, then fails outstanding loaded quests of that run. */
    @Override
    public void onClosed(RunOutcome outcome) {
        var run = outcome.run().identity();
        settlement.execute(() -> {
            ended.record(outcome);
            for (var quest : expired(progression.getAllQuests(), held ->
                    RunQuestGate.assignedRun(held).filter(run::equals).isPresent())) {
                fail(quest);
            }
        });
    }

    /** Reconciles loaded shared quests and early connections after LWE can publish resumed runs. */
    public void reconcileLoaded() {
        settlement.execute(() -> settle(expired(progression.getAllQuests(), missingRuns())));
    }

    /** Reconciles personal quests as the core restores their holder's index. */
    public void reconcile(Collection<UUID> ids) {
        if (ids.isEmpty()) return;

        var snapshot = List.copyOf(ids);
        settlement.execute(() -> {
            var quests = snapshot.stream().<AbstractQuestProgression<?>>map(progression::getLiveQuest).toList();
            settle(expired(quests, missingRuns()));
        });
    }

    private Predicate<AbstractQuestProgression<?>> missingRuns() {
        var active = source.runs().stream().map(RunSnapshot::identity).collect(Collectors.toUnmodifiableSet());
        return quest -> RunQuestGate.assignedRun(quest)
            .filter(run -> active.contains(run) || settling.isSettling(run))
            .isEmpty();
    }

    private List<AbstractQuestProgression<?>> expired(Collection<AbstractQuestProgression<?>> quests,
                                                      Predicate<AbstractQuestProgression<?>> expired) {
        return quests.stream()
            .filter(quest -> quest != null && !quest.isCompleted() && RunQuestGate.constrained(quest.getAsset())
                && expired.test(quest))
            .toList();
    }

    // A quest still running after its run closed missed the final credit, its holder offline then.
    private void settle(List<AbstractQuestProgression<?>> quests) {
        for (var quest : quests) {
            var outcome = recordedFor(quest);
            if (outcome.isEmpty()) {
                fail(quest);
                continue;
            }
            if (!replaying.add(quest.getId())) continue;

            settling.creditLate(outcome.get(), within(quest)).whenComplete((ignored, failure) -> settlement.execute(() -> {
                try {
                    if (failure != null) LOGGER.atWarning().withCause(failure).log("Late final credit failed for quest %s", quest.getId());
                    fail(quest);
                } finally {
                    replaying.remove(quest.getId());
                }
            }));
        }
    }

    private Optional<RunOutcome> recordedFor(AbstractQuestProgression<?> quest) {
        return RunQuestGate.assignedRun(quest).flatMap(ended::find).filter(outcome -> quest.getPlayers().stream()
            .anyMatch(id -> players.isOnline(id) && outcome.run().participants().contains(id)));
    }

    private static Predicate<AbstractQuestProgression<?>> within(AbstractQuestProgression<?> root) {
        return quest -> {
            for (var ancestor = quest; ancestor != null; ancestor = ancestor.getParent()) {
                if (ancestor.getId().equals(root.getId())) return true;
            }
            return false;
        };
    }

    private void fail(AbstractQuestProgression<?> quest) {
        UUID online = quest.getPlayers().stream().filter(players::isOnline).findFirst().orElse(null);
        if (online == null) fail(quest.getId());
        else players.update(online, player -> fail(quest.getId()));
    }

    private void fail(UUID questId) {
        progression.progress(new FailIncompleteVisitor(), List.of(questId));
    }

    private static final class FailIncompleteVisitor extends SetStateVisitor {

        private FailIncompleteVisitor() {
            super(QuestState.FAILED);
        }

        /** Rechecks completion inside the operation to preserve a concurrent success. */
        @Override
        public void progress(AbstractQuestProgression<?> quest) {
            QuestOperation<AbstractQuestProgression<?>> failIncomplete = target -> !target.isCompleted()
                && new AbstractQuestProgression.SetState(QuestState.FAILED).applyTo(target);
            quest.apply(failIncomplete);
        }
    }
}
