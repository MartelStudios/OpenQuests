package com.martelstudios.openquests.livingworldquests.constraints;

import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.QuestState;
import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.core.utils.EntityComponents;
import com.martelstudios.openquests.core.utils.Players;
import com.martelstudios.openquests.core.visitors.QuestVisitor;
import com.martelstudios.openquests.livingworldquests.FakeLweSource;
import com.martelstudios.openquests.livingworldquests.run.RunEnding;
import com.martelstudios.openquests.livingworldquests.run.RunEndSettlement;
import com.martelstudios.openquests.livingworldquests.run.RunIdentity;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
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

    private static RunQuestEnder ender(TestQuest quest, FakeLweSource source) {
        return new RunQuestEnder(new SingleQuestStore(quest), new NoOnlinePlayers(), source, new RunEndSettlement(), Runnable::run);
    }

    private static final class SingleQuestStore extends QuestProgressionService {
        private final TestQuest quest;

        private SingleQuestStore(TestQuest quest) {
            super(null, null, Clock.systemUTC(), null);
            this.quest = quest;
        }

        /** Supplies the same quest during the reconciliation scan and its state transition. */
        @Override
        public Collection<AbstractQuestProgression<?>> getAllQuests() {
            return List.of(quest);
        }

        /** Runs the actual end visitor over the selected test quest. */
        @Override
        public <Q extends AbstractQuestProgression<?>> void progress(QuestVisitor<Q> visitor, Collection<UUID> ids) {
            if (ids.contains(quest.getId())) visitor.progress(visitor.getQuestType().cast(quest));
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
