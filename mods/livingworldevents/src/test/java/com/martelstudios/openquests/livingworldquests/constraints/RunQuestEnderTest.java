package com.martelstudios.openquests.livingworldquests.constraints;

import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.QuestState;
import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.core.utils.EntityComponents;
import com.martelstudios.openquests.core.utils.Players;
import com.martelstudios.openquests.core.visitors.QuestVisitor;
import com.martelstudios.openquests.livingworldquests.FakeLweSource;
import com.martelstudios.openquests.livingworldquests.run.EndedRuns;
import com.martelstudios.openquests.livingworldquests.run.RunEndCreditListener;
import com.martelstudios.openquests.livingworldquests.run.RunEnding;
import com.martelstudios.openquests.livingworldquests.run.RunEndSettlement;
import com.martelstudios.openquests.livingworldquests.run.RunIdentity;
import com.martelstudios.openquests.livingworldquests.run.RunOutcome;
import com.martelstudios.openquests.livingworldquests.run.RunSnapshot;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import static com.martelstudios.openquests.livingworldquests.constraints.RunQuestFixture.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class RunQuestEnderTest {

    private final RunIdentity run = new RunIdentity("Arena", 42);

    @Test
    void endOfOwnRunFailsIncompleteQuest() {
        var quest = quest(true, run);
        ender(quest, new FakeLweSource(List.of())).onClosed(outcome(run, RunEnding.DAWN));

        assertEquals(QuestState.FAILED, quest.getState());
    }

    @Test
    void endOfOwnRunLeavesCompleteQuest() {
        var quest = quest(true, run);
        quest.getReplica().replay(new AbstractQuestProgression.SetState(QuestState.SUCCESSFUL));
        ender(quest, new FakeLweSource(List.of())).onClosed(outcome(run, RunEnding.DAWN));

        assertEquals(QuestState.SUCCESSFUL, quest.getState());
    }

    @Test
    void endOfOtherRunLeavesQuest() {
        var quest = quest(true, run);
        ender(quest, new FakeLweSource(List.of())).onClosed(outcome(new RunIdentity("Elsewhere", 42), RunEnding.DAWN));

        assertEquals(QuestState.IN_PROGRESS, quest.getState());
    }

    @Test
    void brokenEndingFailsQuest() {
        var quest = quest(true, run);
        ender(quest, new FakeLweSource(List.of())).onClosed(outcome(run, RunEnding.BROKEN));

        assertEquals(QuestState.FAILED, quest.getState());
    }

    @Test
    void missingRunAtReadinessFailsQuest() {
        var quest = quest(true, run);
        var unrelated = snapshot(new RunIdentity("Elsewhere", 42));
        ender(quest, new FakeLweSource(List.of(unrelated))).reconcileLoaded();

        assertEquals(QuestState.FAILED, quest.getState());
    }

    @Test
    void resumedRunKeepsQuestInProgress() {
        var quest = quest(true, run);
        ender(quest, new FakeLweSource(List.of(snapshot(run)))).reconcileLoaded();

        assertEquals(QuestState.IN_PROGRESS, quest.getState());
    }


    @Test
    void participantOfflineAtTheEndGetsTheRecordedFinalCreditOnReturn() {
        var player = UUID.randomUUID();
        var quest = quest(true, run);
        quest.getReplica().replay(new AbstractQuestProgression.Join(player));
        var store = new SingleQuestStore(quest);
        var players = new SwitchablePlayers();
        var settlement = new RunEndSettlement();
        settlement.subscribe((RunEndCreditListener) (moment, within) -> {
            if (within.test(quest)) quest.getReplica().replay(new AbstractQuestProgression.SetState(QuestState.SUCCESSFUL));
            return CompletableFuture.completedFuture(null);
        });
        var ender = new RunQuestEnder(store, players, new FakeLweSource(List.of()), settlement,
            new EndedRuns(null, Clock.systemUTC()), Runnable::run);

        store.loaded = false;
        ender.onClosed(endedWith(run, RunEnding.SUCCESS, player));
        assertEquals(QuestState.IN_PROGRESS, quest.getState());

        store.loaded = true;
        players.online.add(player);
        ender.reconcile(List.of(quest.getId()));
        assertEquals(QuestState.SUCCESSFUL, quest.getState());
    }

    @Test
    void returningParticipantWithoutQualifyingCreditStillFails() {
        var player = UUID.randomUUID();
        var quest = quest(true, run);
        quest.getReplica().replay(new AbstractQuestProgression.Join(player));
        var players = new SwitchablePlayers();
        players.online.add(player);
        var ended = new EndedRuns(null, Clock.systemUTC());
        ended.record(endedWith(run, RunEnding.FAILED, player));
        var ender = new RunQuestEnder(new SingleQuestStore(quest), players, new FakeLweSource(List.of()),
            new RunEndSettlement(), ended, Runnable::run);

        ender.reconcile(List.of(quest.getId()));

        assertEquals(QuestState.FAILED, quest.getState());
    }

    private static RunOutcome endedWith(RunIdentity run, RunEnding ending, UUID participant) {
        var snapshot = new RunSnapshot(run.world(), "test", "Test", run.token(), "running", 0, null, List.of(participant),
            Map.of(), null);
        return new RunOutcome(snapshot, Optional.of(ending), ending.name(), null, 0);
    }

    private static RunQuestEnder ender(TestQuest quest, FakeLweSource source) {
        return new RunQuestEnder(new SingleQuestStore(quest), new NoOnlinePlayers(), source, new RunEndSettlement(),
            new EndedRuns(null, Clock.systemUTC()), Runnable::run);
    }

    private static final class SingleQuestStore extends QuestProgressionService {
        private final TestQuest quest;
        boolean loaded = true;

        private SingleQuestStore(TestQuest quest) {
            super(null, null, Clock.systemUTC(), null);
            this.quest = quest;
        }

        /** Supplies the same quest during the reconciliation scan and its state transition. */
        @Override
        public Collection<AbstractQuestProgression<?>> getAllQuests() {
            return loaded ? List.of(quest) : List.of();
        }

        /** Resolves the quest from a player's index while it is loaded and running. */
        @Override
        public AbstractQuestProgression<?> getLiveQuest(UUID questId) {
            return loaded && quest.getId().equals(questId) && !quest.isCompleted() ? quest : null;
        }

        /** Runs the actual end visitor over the selected test quest. */
        @Override
        public <Q extends AbstractQuestProgression<?>> void progress(QuestVisitor<Q> visitor, Collection<UUID> ids) {
            if (ids.contains(quest.getId())) visitor.progress(visitor.getQuestType().cast(quest));
        }
    }

    private static final class SwitchablePlayers implements Players {
        final Set<UUID> online = new HashSet<>();

        /** Lets a test connect a participant between the run's end and its return. */
        @Override
        public boolean isOnline(UUID playerId) {
            return online.contains(playerId);
        }

        /** Lists the players the test connected. */
        @Override
        public Collection<UUID> online() {
            return Set.copyOf(online);
        }

        /** Runs the write at once, as a world thread would later. */
        @Override
        public void update(UUID playerId, Consumer<EntityComponents> action) {
            action.accept(null);
        }
    }

    private static final class NoOnlinePlayers implements Players {
        /** Exercises settlements without an online holder. */
        @Override
        public boolean isOnline(UUID playerId) {
            return false;
        }

        /** Ensures no player needs to be loaded to settle a bound quest. */
        @Override
        public Collection<UUID> online() {
            return List.of();
        }

        /** Fails if settlement tries to read an offline player's entity data. */
        @Override
        public void update(UUID playerId, Consumer<EntityComponents> action) {
            throw new AssertionError("No player is online");
        }
    }
}
