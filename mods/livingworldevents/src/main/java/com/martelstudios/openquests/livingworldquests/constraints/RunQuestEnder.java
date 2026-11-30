package com.martelstudios.openquests.livingworldquests.constraints;

import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.QuestOperation;
import com.martelstudios.openquests.core.models.QuestState;
import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.core.utils.Players;
import com.martelstudios.openquests.core.visitors.SetStateVisitor;
import com.martelstudios.openquests.livingworldquests.lwe.LweSource;
import com.martelstudios.openquests.livingworldquests.run.RunCloseListener;
import com.martelstudios.openquests.livingworldquests.run.RunOutcome;
import com.martelstudios.openquests.livingworldquests.run.RunSnapshot;
import com.martelstudios.openquests.livingworldquests.run.SettlingRuns;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** Settles incomplete quests after final credit and when their run cannot be restored. */
public final class RunQuestEnder implements RunCloseListener {

    private final QuestProgressionService progression;
    private final Players players;
    private final LweSource source;
    private final SettlingRuns settling;
    private final Executor settlement;

    /** Keeps quest scans and resulting writes outside LWE's tick. */
    public RunQuestEnder(QuestProgressionService progression, Players players, LweSource source, SettlingRuns settling,
                         Executor settlement) {
        this.progression = progression;
        this.players = players;
        this.source = source;
        this.settling = settling;
        this.settlement = settlement;
    }

    /** Fails outstanding quests for the ended run, even if nobody is still participating. */
    @Override
    public void onClosed(RunOutcome outcome) {
        var ended = outcome.run().identity();
        settlement.execute(() -> failWhere(progression.getAllQuests(), quest ->
            RunQuestGate.assignedRun(quest).filter(ended::equals).isPresent()));
    }

    /** Reconciles loaded shared quests and early connections after LWE can publish resumed runs. */
    public void reconcileLoaded() {
        settlement.execute(() -> failWhere(progression.getAllQuests(), missingRuns()));
    }

    /** Reconciles personal quests as the core restores their holder's index. */
    public void reconcile(Collection<UUID> ids) {
        if (ids.isEmpty()) return;

        var snapshot = List.copyOf(ids);
        settlement.execute(() -> {
            var quests = snapshot.stream().map(progression::getLiveQuest).toList();
            failWhere(quests, missingRuns());
        });
    }

    private Predicate<AbstractQuestProgression<?>> missingRuns() {
        var active = source.runs().stream().map(RunSnapshot::identity).collect(Collectors.toUnmodifiableSet());
        return quest -> RunQuestGate.assignedRun(quest)
            .filter(run -> active.contains(run) || settling.isSettling(run))
            .isEmpty();
    }

    private void failWhere(Collection<AbstractQuestProgression<?>> quests, Predicate<AbstractQuestProgression<?>> expired) {
        for (var quest : quests) {
            if (quest == null || quest.isCompleted() || !RunQuestGate.constrained(quest.getAsset())
                    || !expired.test(quest)) continue;

            UUID online = quest.getPlayers().stream().filter(players::isOnline).findFirst().orElse(null);
            if (online == null) fail(quest.getId());
            else players.update(online, player -> fail(quest.getId()));
        }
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
