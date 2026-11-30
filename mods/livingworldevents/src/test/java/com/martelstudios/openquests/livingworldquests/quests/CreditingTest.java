package com.martelstudios.openquests.livingworldquests.quests;

import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.martelstudios.openquests.core.models.AbstractQuestProgression;
import com.martelstudios.openquests.core.models.OpenQuestAsset;
import com.martelstudios.openquests.core.services.QuestProgressionService;
import com.martelstudios.openquests.core.stores.QuestStoreComponent;
import com.martelstudios.openquests.core.utils.EntityComponents;
import com.martelstudios.openquests.core.utils.Players;
import com.martelstudios.openquests.core.visitors.QuestVisitor;
import com.martelstudios.openquests.livingworldquests.quests.playeraction.PlayerActionFeature;
import com.martelstudios.openquests.livingworldquests.quests.runstep.RunStepFeature;
import com.martelstudios.openquests.livingworldquests.run.PlayerAction;
import com.martelstudios.openquests.livingworldquests.run.PlayerActionKind;
import com.martelstudios.openquests.livingworldquests.run.RunEvents;
import com.martelstudios.openquests.livingworldquests.run.RunSnapshot;
import com.martelstudios.openquests.livingworldquests.run.RunStep;
import com.martelstudios.openquests.livingworldquests.run.RunStepReached;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CreditingTest {

    private final UUID first = UUID.randomUUID();
    private final UUID second = UUID.randomUUID();
    private final UUID offline = UUID.randomUUID();
    private final RunSnapshot run = new RunSnapshot("Arena", "test_event", "Test", 42, "running", 0, null,
        List.of(first, offline, second, first), Map.of(), null);

    @Test
    void participantsAreEachCreditedOnce() {
        var progression = new RecordingProgression();
        var events = stepEvents(progression, List.of(first, offline, second));

        events.step(new RunStepReached(run, RunStep.STAGE, null, "1", null));

        assertEquals(List.of(first, offline, second), progression.actors);
    }

    @Test
    void offlineParticipantIsSkippedWithoutStoppingOthers() {
        var progression = new RecordingProgression();
        var events = stepEvents(progression, List.of(first, second));

        events.step(new RunStepReached(run, RunStep.STAGE, null, "1", null));

        assertEquals(List.of(first, second), progression.actors);
    }

    @Test
    void actionWithoutPlayerCreditsNobody() {
        var progression = new RecordingProgression();
        var events = new RunEvents();
        new PlayerActionFeature(moments(progression, List.of(first, second))).register(progression, events);

        events.action(new PlayerAction(run, PlayerActionKind.POINT_SEALED, null, Map.of()));

        assertTrue(progression.actors.isEmpty());
    }

    private static RunEvents stepEvents(RecordingProgression progression, List<UUID> online) {
        var events = new RunEvents();
        new RunStepFeature(moments(progression, online)).register(progression, events);
        return events;
    }

    private static LwePlayerMoments moments(RecordingProgression progression, List<UUID> online) {
        return new LwePlayerMoments(new OnlinePlayers(online), new ComponentType<>(), progression, (quest, token) -> true);
    }

    private static final class RecordingProgression extends QuestProgressionService {
        private final List<UUID> actors = new ArrayList<>();

        private RecordingProgression() {
            super(null, null, Clock.systemUTC(), null);
        }

        /** Leaves the shared codec registry independent of moment delivery tests. */
        @Override
        public <Q extends AbstractQuestProgression<Q>, A extends OpenQuestAsset> void registerQuestType(
                String id, Class<A> assetClass, BuilderCodec<A> assetCodec, Class<Q> questClass, BuilderCodec<Q> questCodec) {}

        /** Records the actor that reaches the core visitor. */
        @Override
        public <Q extends AbstractQuestProgression<?>> void progress(QuestVisitor<Q> visitor, Collection<UUID> ids) {
            actors.add(visitor.getActorId());
        }
    }

    private record OnlinePlayers(List<UUID> players) implements Players {
        /** Distinguishes players whose components can be reached without a disk read. */
        @Override
        public boolean isOnline(UUID playerId) {
            return players.contains(playerId);
        }

        /** Provides only the ready players for this test. */
        @Override
        public Collection<UUID> online() {
            return players;
        }

        /** Fails if credit attempts to read offline data. */
        @Override
        public void update(UUID playerId, Consumer<EntityComponents> action) {
            assertTrue(isOnline(playerId));
            action.accept(new QuestComponents());
        }
    }

    private static final class QuestComponents implements EntityComponents {
        private final QuestStoreComponent quests = new QuestStoreComponent();

        /** Supplies the one component read by moment delivery. */
        @Override
        @SuppressWarnings("unchecked")
        public <T extends Component<EntityStore>> T getComponent(ComponentType<EntityStore, T> type) {
            return (T) quests;
        }

        /** Ensures the code under test only reads the already mounted quest store. */
        @Override
        public <T extends Component<EntityStore>> T ensureAndGetComponent(ComponentType<EntityStore, T> type) {
            throw new UnsupportedOperationException();
        }

        /** Ensures moment delivery does not modify component ownership. */
        @Override
        public <T extends Component<EntityStore>> boolean removeComponent(ComponentType<EntityStore, T> type) {
            throw new UnsupportedOperationException();
        }

        /** Represents a player whose data is available through a holder. */
        @Override
        public Ref<EntityStore> getReference() {
            return null;
        }
    }
}
